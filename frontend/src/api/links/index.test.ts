import { expect, it, vi } from 'vitest'
import { createLink, listLinks } from '.'

const link = {
  code: 'abc123',
  url: 'https://exemplo.com/pagina',
  createdAt: '2026-12-20T13:00:00.123456Z',
  expiresAt: null,
  clickCount: 4,
}

function stubFetch(answer: () => Promise<Response>) {
  const fetch = vi.fn((_path: string, _init?: RequestInit) => answer())
  vi.stubGlobal('fetch', fetch)
  return fetch
}

function answers(body: string, status = 200) {
  return stubFetch(() => Promise.resolve(new Response(body, { status })))
}

it('lê a primeira página de links', async () => {
  const fetch = answers(
    JSON.stringify({ items: [{ ...link, expiresAt: '2027-01-02T03:04:05Z' }], nextCursor: 40 }),
  )

  expect(await listLinks(null)).toEqual({
    ok: true,
    value: {
      links: [
        {
          ...link,
          createdAt: new Date(Date.UTC(2026, 11, 20, 13, 0, 0, 123)),
          expiresAt: new Date(Date.UTC(2027, 0, 2, 3, 4, 5)),
        },
      ],
      nextCursor: 40,
    },
  })
  expect(fetch.mock.calls[0]?.[0]).toBe('/api/links')
})

it('pede a próxima página pelo cursor e lê o fim da lista', async () => {
  const fetch = answers(JSON.stringify({ items: [], nextCursor: null }))

  expect(await listLinks(40)).toEqual({ ok: true, value: { links: [], nextCursor: null } })
  expect(fetch.mock.calls[0]?.[0]).toBe('/api/links?cursor=40')
})

it('envia a URL e a expiração como instante', async () => {
  const fetch = answers(JSON.stringify(link), 201)
  const expiresAt = new Date(Date.UTC(2027, 0, 2, 3, 4))

  const result = await createLink({ url: link.url, expiresAt })

  expect(result).toMatchObject({ ok: true, value: { code: 'abc123', expiresAt: null } })
  const init = fetch.mock.calls[0]?.[1]
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual({
    url: link.url,
    expiresAt: '2027-01-02T03:04:00.000Z',
  })
})

it('omite a expiração quando ela não existe', async () => {
  const fetch = answers(JSON.stringify(link), 201)

  await createLink({ url: link.url, expiresAt: null })

  expect(JSON.parse(String(fetch.mock.calls[0]?.[1]?.body))).toEqual({ url: link.url })
})

it('recusa uma expiração inválida sem chamar a API', async () => {
  const fetch = answers(JSON.stringify(link), 201)

  expect(await createLink({ url: link.url, expiresAt: new Date('data inválida') })).toEqual({
    ok: false,
    error: {
      _tag: 'InvalidLink',
      errors: [{ field: 'expiresAt', message: 'Informe uma data válida.' }],
    },
  })
  expect(fetch).not.toHaveBeenCalled()
})

it('devolve os erros de campo do 400', async () => {
  const errors = [{ field: 'url', message: 'Informe uma URL http ou https.' }]
  answers(JSON.stringify({ title: 'Bad Request', status: 400, errors }), 400)

  expect(await createLink({ url: 'x', expiresAt: null })).toEqual({
    ok: false,
    error: { _tag: 'InvalidLink', errors },
  })
})

it.each([
  ['400 sem erros de campo', JSON.stringify({ status: 400 }), 400],
  ['502 em HTML', '<h1>Bad Gateway</h1>', 502],
])('trata %s como falha de HTTP', async (_name, body, status) => {
  answers(body, status)

  expect(await createLink({ url: 'x', expiresAt: null })).toEqual({
    ok: false,
    error: { _tag: 'HttpError', status },
  })
})

it.each([
  ['com link fora do contrato', JSON.stringify({ items: [{ code: 'abc123' }], nextCursor: null })],
  ['sem nextCursor', JSON.stringify({ items: [], hasNext: false })],
  ['com nextCursor zero', JSON.stringify({ items: [], nextCursor: 0 })],
  ['com nextCursor quebrado', JSON.stringify({ items: [], nextCursor: 1.5 })],
  ['que não é JSON', '<!doctype html>'],
])('recusa resposta %s', async (_name, body) => {
  answers(body)

  expect(await listLinks(null)).toEqual({ ok: false, error: { _tag: 'UnexpectedResponse' } })
})

it('trata queda de rede como NetworkError', async () => {
  stubFetch(() => Promise.reject(new TypeError('Failed to fetch')))

  expect(await listLinks(null)).toEqual({ ok: false, error: { _tag: 'NetworkError' } })
})
