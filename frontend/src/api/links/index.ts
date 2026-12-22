import { z } from 'zod'

const requestTimeoutMs = 15_000

const instant = z.iso.datetime({ offset: true }).transform((text) => new Date(text))

const linkSchema = z.object({
  code: z.string().min(1),
  url: z.string(),
  createdAt: instant,
  expiresAt: instant.nullable(),
  clickCount: z.number(),
})

const linkPageSchema = z
  .object({ items: z.array(linkSchema), nextCursor: z.int().positive().nullable() })
  .transform(({ items, nextCursor }) => ({ links: items, nextCursor }))

const fieldErrorSchema = z.object({ field: z.string(), message: z.string() })

const problemSchema = z.object({ errors: z.array(fieldErrorSchema).min(1) })

export type Link = z.infer<typeof linkSchema>

export type LinkPage = z.infer<typeof linkPageSchema>

export type FieldError = z.infer<typeof fieldErrorSchema>

export type NewLink = { readonly url: string; readonly expiresAt: Date | null }

type NetworkError = { readonly _tag: 'NetworkError' }

export type RequestError =
  | NetworkError
  | { readonly _tag: 'HttpError'; readonly status: number }
  | { readonly _tag: 'UnexpectedResponse' }

export type InvalidLink = { readonly _tag: 'InvalidLink'; readonly errors: readonly FieldError[] }

export type Result<Value, Failure> =
  { readonly ok: true; readonly value: Value } | { readonly ok: false; readonly error: Failure }

const invalidExpiry: InvalidLink = {
  _tag: 'InvalidLink',
  errors: [{ field: 'expiresAt', message: 'Informe uma data válida.' }],
}

type Answer = { readonly status: number; readonly successful: boolean; readonly body: unknown }

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

async function send(path: string, init: RequestInit = {}): Promise<Result<Answer, NetworkError>> {
  try {
    const response = await fetch(path, { ...init, signal: AbortSignal.timeout(requestTimeoutMs) })
    const body = parseJson(await response.text())
    return { ok: true, value: { status: response.status, successful: response.ok, body } }
  } catch {
    return { ok: false, error: { _tag: 'NetworkError' } }
  }
}

function readAnswer<Value>(
  { status, successful, body }: Answer,
  schema: z.ZodType<Value>,
): Result<Value, RequestError> {
  if (!successful) {
    return { ok: false, error: { _tag: 'HttpError', status } }
  }
  const parsed = schema.safeParse(body)
  return parsed.success
    ? { ok: true, value: parsed.data }
    : { ok: false, error: { _tag: 'UnexpectedResponse' } }
}

export async function listLinks(cursor: number | null): Promise<Result<LinkPage, RequestError>> {
  const sent = await send(cursor === null ? '/api/links' : `/api/links?cursor=${cursor}`)
  return sent.ok ? readAnswer(sent.value, linkPageSchema) : sent
}

export async function createLink({
  url,
  expiresAt,
}: NewLink): Promise<Result<Link, RequestError | InvalidLink>> {
  if (expiresAt && Number.isNaN(expiresAt.getTime())) {
    return { ok: false, error: invalidExpiry }
  }
  const sent = await send('/api/links', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ url, ...(expiresAt && { expiresAt }) }),
  })
  if (!sent.ok) {
    return sent
  }
  const problem = problemSchema.safeParse(sent.value.body)
  if (sent.value.status === 400 && problem.success) {
    return { ok: false, error: { _tag: 'InvalidLink', errors: problem.data.errors } }
  }
  return readAnswer(sent.value, linkSchema)
}
