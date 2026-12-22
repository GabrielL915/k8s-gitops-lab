import { act, fireEvent, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { Links } from '.'

type LinkJson = {
  code: string
  url: string
  createdAt: string
  expiresAt: string | null
  clickCount: number
}

type Call = { method: string; path: string; body: unknown; answer: (response: Response) => void }

function linkJson(changes: Partial<LinkJson> = {}): LinkJson {
  return {
    code: 'abc123',
    url: 'https://exemplo.com/pagina',
    createdAt: '2026-12-20T13:00:00Z',
    expiresAt: null,
    clickCount: 0,
    ...changes,
  }
}

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status })
}

function page(items: LinkJson[], hasNext = false) {
  return json({ items, hasNext })
}

function stubServer() {
  const calls: Call[] = []
  vi.stubGlobal('fetch', (path: string, init?: RequestInit) => {
    const body: unknown = init?.body === undefined ? undefined : JSON.parse(String(init.body))
    return new Promise<Response>((resolve) => {
      calls.push({ method: init?.method ?? 'GET', path, body, answer: resolve })
    })
  })
  return {
    calls,
    async answer(index: number, response: Response) {
      await act(async () => {
        calls[index]?.answer(response)
        await new Promise((resolve) => setTimeout(resolve))
      })
    },
  }
}

async function renderWithPage(response: Response) {
  const server = stubServer()
  render(<Links />)
  await server.answer(0, response)
  return server
}

function button(name: string) {
  return screen.getByRole('button', { name })
}

function returnToTab() {
  fireEvent.focus(window)
  fireEvent(document, new Event('visibilitychange'))
}

describe('lista', () => {
  it('avisa que está carregando e depois mostra os dados do link', async () => {
    const server = stubServer()
    render(<Links />)
    expect(screen.getByRole('status').textContent).toBe('Carregando…')

    await server.answer(
      0,
      page([linkJson({ clickCount: 1234, expiresAt: '2999-01-02T03:04:00Z' })]),
    )

    const item = screen.getByRole('listitem')
    const link = within(item).getByRole('link', { name: 'http://localhost:3000/r/abc123' })
    expect(link.getAttribute('href')).toBe('http://localhost:3000/r/abc123')
    expect(link.getAttribute('target')).toBe('_blank')
    expect(item.textContent).toContain('https://exemplo.com/pagina')
    expect(item.textContent).toContain('1.234 cliques')
    expect(item.textContent).toContain('Criado em 20/12/2026, 10:00')
    expect(item.textContent).toContain('Expira em 02/01/2999, 00:04')
    expect(screen.getByRole('status').textContent).toBe('')
    expect(screen.queryByRole('navigation')).toBeNull()
  })

  it('diz quando o link expirou e quando não expira', async () => {
    await renderWithPage(
      page([linkJson({ expiresAt: '2020-01-01T00:00:00Z' }), linkJson({ code: 'def456' })]),
    )

    const [expired, permanent] = screen.getAllByRole('listitem')
    expect(expired?.textContent).toContain('Expirado')
    expect(permanent?.textContent).toContain('Sem expiração')
  })

  it('explica a lista vazia', async () => {
    await renderWithPage(page([]))

    expect(screen.getByText(/Nenhum link ainda/)).toBeDefined()
  })

  it('mostra a falha e carrega ao tentar de novo', async () => {
    const server = await renderWithPage(json({}, 500))
    expect(screen.getByRole('alert').textContent).toContain('Não foi possível carregar os links.')

    await userEvent.click(button('Tentar de novo'))
    await server.answer(1, page([linkJson()]))

    expect(screen.queryByRole('alert')).toBeNull()
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
  })

  it('avança e volta de página só quando ela existe', async () => {
    const server = await renderWithPage(page([linkJson({ code: 'novo' })], true))
    expect(screen.queryByRole('button', { name: 'Página anterior' })).toBeNull()

    await userEvent.click(button('Próxima página'))
    expect(server.calls[1]?.path).toBe('/api/links?page=1')
    expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'Links criados' }))
    await server.answer(1, page([linkJson({ code: 'antigo' })]))

    expect(screen.getByRole('status').textContent).toBe('Página 2')
    expect(screen.getByRole('link').textContent).toContain('/r/antigo')
    expect(screen.queryByRole('button', { name: 'Próxima página' })).toBeNull()

    await userEvent.click(button('Página anterior'))
    expect(server.calls[2]?.path).toBe('/api/links?page=0')
  })

  it('mantém a página visível quando a próxima falha', async () => {
    const server = await renderWithPage(page([linkJson()], true))

    await userEvent.click(button('Próxima página'))
    await server.answer(1, json({}, 503))

    expect(screen.getByRole('alert').textContent).toContain('Não foi possível abrir a página 2.')
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
  })

  it('atualiza os cliques uma vez quando a aba volta ao foco', async () => {
    const server = await renderWithPage(page([linkJson({ clickCount: 0 })]))

    returnToTab()
    expect(server.calls).toHaveLength(2)
    await server.answer(1, page([linkJson({ clickCount: 1 })]))

    expect(screen.getByRole('listitem').textContent).toContain('1 clique')
    expect(screen.getByRole('listitem').textContent).not.toContain('cliques')
  })

  it('ignora a resposta antiga que chega depois da nova', async () => {
    const server = await renderWithPage(page([linkJson({ code: 'inicio' })], true))

    returnToTab()
    await userEvent.click(button('Próxima página'))
    await server.answer(2, page([linkJson({ code: 'segunda' })]))
    await server.answer(1, page([linkJson({ code: 'atrasada' })]))

    expect(screen.getByRole('link').textContent).toContain('/r/segunda')
  })
})
