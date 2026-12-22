import type { FieldError, InvalidLink, Link, RequestError, Result } from '../../../../api/links'

export type RejectionMessages = {
  readonly url?: string
  readonly expiresAt?: string
  readonly form?: string
}

export type CreateState =
  | { readonly status: 'editing' }
  | { readonly status: 'submitting' }
  | { readonly status: 'rejected'; readonly messages: RejectionMessages }
  | { readonly status: 'failed'; readonly error: RequestError }
  | { readonly status: 'created'; readonly link: Link }

function placeOf(field: string): keyof RejectionMessages {
  return field === 'url' || field === 'expiresAt' ? field : 'form'
}

function groupByPlace(errors: readonly FieldError[]): RejectionMessages {
  return errors.reduce<RejectionMessages>((messages, { field, message }) => {
    const place = placeOf(field)
    const previous = messages[place]
    return { ...messages, [place]: previous ? `${previous} ${message}` : message }
  }, {})
}

export function afterAnswer(result: Result<Link, RequestError | InvalidLink>): CreateState {
  if (result.ok) {
    return { status: 'created', link: result.value }
  }
  if (result.error._tag === 'InvalidLink') {
    return { status: 'rejected', messages: groupByPlace(result.error.errors) }
  }
  return { status: 'failed', error: result.error }
}
