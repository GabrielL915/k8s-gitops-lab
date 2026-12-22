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

function page(items: LinkJson[], nextCursor: number | null = null) {
  return json({ items, nextCursor })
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

function listStatus() {
  const list = screen.getByRole('region', { name: 'Links criados' })
  return within(list).getByRole('status').textContent
}

function changeVisibility(state: DocumentVisibilityState) {
  const visibility = vi.spyOn(document, 'visibilityState', 'get').mockReturnValue(state)
  fireEvent(document, new Event('visibilitychange'))
  visibility.mockRestore()
}

describe('lista', () => {
  it('avisa que está carregando e depois mostra os dados do link', async () => {
    const server = stubServer()
    render(<Links />)
    expect(listStatus()).toBe('Carregando…')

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
    expect(listStatus()).toBe('')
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
    const server = await renderWithPage(page([linkJson({ code: 'novo' })], 40))
    expect(screen.queryByRole('button', { name: 'Página anterior' })).toBeNull()

    await userEvent.click(button('Próxima página'))
    expect(server.calls[1]?.path).toBe('/api/links?cursor=40')
    expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'Links criados' }))
    await server.answer(1, page([linkJson({ code: 'antigo' })], 20))
    expect(listStatus()).toBe('Página 2')
    expect(screen.getByRole('link').textContent).toContain('/r/antigo')

    await userEvent.click(button('Próxima página'))
    expect(server.calls[2]?.path).toBe('/api/links?cursor=20')
    await server.answer(2, page([linkJson({ code: 'primeiro' })]))
    expect(listStatus()).toBe('Página 3')
    expect(screen.queryByRole('button', { name: 'Próxima página' })).toBeNull()

    await userEvent.click(button('Página anterior'))
    expect(server.calls[3]?.path).toBe('/api/links?cursor=40')
    await server.answer(3, page([linkJson({ code: 'antigo' })], 20))
    expect(listStatus()).toBe('Página 2')

    await userEvent.click(button('Página anterior'))
    expect(server.calls[4]?.path).toBe('/api/links')
    await server.answer(4, page([linkJson({ code: 'novo' })], 40))
    expect(listStatus()).toBe('Página 1')
  })

  it('mantém a página visível quando a próxima falha', async () => {
    const server = await renderWithPage(page([linkJson()], 40))

    await userEvent.click(button('Próxima página'))
    await server.answer(1, json({}, 503))

    expect(screen.getByRole('alert').textContent).toContain('Não foi possível abrir a página 2.')
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
    expect(listStatus()).toBe('Página 1')

    await userEvent.click(button('Tentar de novo'))
    expect(server.calls[2]?.path).toBe('/api/links?cursor=40')
  })

  it('continua na mesma página quando a atualização dela falha', async () => {
    const server = await renderWithPage(page([linkJson()], 40))
    await userEvent.click(button('Próxima página'))
    await server.answer(1, page([linkJson({ code: 'antigo' })]))

    changeVisibility('visible')
    expect(server.calls[2]?.path).toBe('/api/links?cursor=40')
    expect(listStatus()).toBe('Página 2')
    await server.answer(2, json({}, 503))

    expect(screen.getByRole('alert').textContent).toContain('A lista pode estar desatualizada.')
    expect(screen.getByRole('link').textContent).toContain('/r/antigo')
  })

  it('atualiza os cliques uma vez quando a aba volta a ficar visível', async () => {
    const server = await renderWithPage(page([linkJson({ clickCount: 0 })]))

    changeVisibility('visible')
    await server.answer(1, page([linkJson({ clickCount: 1 })]))
    fireEvent.focus(window)

    expect(server.calls).toHaveLength(2)
    expect(screen.getByRole('listitem').textContent).toContain('1 clique')
    expect(screen.getByRole('listitem').textContent).not.toContain('cliques')
  })

  it('não atualiza quando a aba fica escondida', async () => {
    const server = await renderWithPage(page([]))

    changeVisibility('hidden')

    expect(server.calls).toHaveLength(1)
  })

  it('não atualiza quando só a janela ganha foco', async () => {
    const server = await renderWithPage(page([]))

    fireEvent.focus(window)

    expect(server.calls).toHaveLength(1)
  })

  it('ignora a resposta antiga que chega depois da nova', async () => {
    const server = await renderWithPage(page([linkJson({ code: 'inicio' })], 40))

    changeVisibility('visible')
    await userEvent.click(button('Próxima página'))
    await server.answer(2, page([linkJson({ code: 'segunda' })]))
    await server.answer(1, page([linkJson({ code: 'atrasada' })]))

    expect(screen.getByRole('link').textContent).toContain('/r/segunda')
  })
})

describe('criação', () => {
  const field = (name: RegExp) => screen.getByLabelText<HTMLInputElement>(name)
  const urlField = () => field(/URL de destino/)
  const expiryField = () => field(/Expira em/)
  const posts = (calls: Call[]) => calls.filter((call) => call.method === 'POST')

  async function submitUrl(url: string) {
    await userEvent.type(urlField(), url)
    await userEvent.click(button('Encurtar'))
  }

  it('cria o link, mostra o endereço curto e atualiza a lista', async () => {
    const server = await renderWithPage(page([]))
    fireEvent.change(expiryField(), { target: { value: '2030-01-02T10:30' } })

    await submitUrl('  https://exemplo.com/novo ')
    expect(server.calls[1]?.body).toEqual({
      url: 'https://exemplo.com/novo',
      expiresAt: '2030-01-02T13:30:00.000Z',
    })
    const created = linkJson({ code: 'novo99' })
    await server.answer(1, json(created, 201))

    const result = screen.getByRole('group', { name: 'Link criado' })
    expect(within(result).getByRole('link').textContent).toBe('http://localhost:3000/r/novo99')
    expect(urlField().value).toBe('')
    expect(expiryField().value).toBe('')

    expect(server.calls[2]?.path).toBe('/api/links')
    await server.answer(2, page([created]))
    expect(screen.getByRole('listitem').textContent).toContain('/r/novo99')
  })

  it('volta à primeira página depois de criar um link', async () => {
    const server = await renderWithPage(page([linkJson()], 40))
    await userEvent.click(button('Próxima página'))
    await server.answer(1, page([linkJson({ code: 'antigo' })]))

    await submitUrl('https://exemplo.com/novo')
    await server.answer(2, json(linkJson({ code: 'novo99' }), 201))

    expect(server.calls[3]?.path).toBe('/api/links')
    await server.answer(3, page([linkJson({ code: 'novo99' })], 40))
    expect(listStatus()).toBe('Página 1')
  })

  it('não envia duas vezes', async () => {
    const server = await renderWithPage(page([]))

    await submitUrl('https://exemplo.com')
    await userEvent.click(button('Encurtando…'))
    await userEvent.type(urlField(), '{Enter}')

    expect(posts(server.calls)).toHaveLength(1)
  })

  it('envia uma vez quando há dois envios antes de a tela mudar, e aceita outro depois da falha', async () => {
    const server = await renderWithPage(page([]))
    await userEvent.type(urlField(), 'https://exemplo.com')
    const submitTwice = () =>
      act(() => {
        fireEvent.submit(urlField())
        fireEvent.submit(urlField())
      })

    submitTwice()
    expect(posts(server.calls)).toHaveLength(1)

    await server.answer(1, json({}, 500))
    submitTwice()
    expect(posts(server.calls)).toHaveLength(2)
  })

  it('mostra o erro da API junto do campo e mantém o que foi digitado', async () => {
    const server = await renderWithPage(page([]))

    await submitUrl('exemplo')
    const errors = [{ field: 'url', message: 'Informe uma URL http ou https.' }]
    await server.answer(1, json({ errors }, 400))

    expect(urlField().getAttribute('aria-invalid')).toBe('true')
    const description = urlField().getAttribute('aria-describedby') ?? ''
    expect(document.getElementById(description)?.textContent).toBe('Informe uma URL http ou https.')
    expect(expiryField().getAttribute('aria-invalid')).toBeNull()
    expect(document.activeElement).toBe(urlField())
    expect(urlField().value).toBe('exemplo')
  })

  it('leva o foco à expiração quando só ela foi recusada', async () => {
    const server = await renderWithPage(page([]))

    await submitUrl('https://exemplo.com')
    const errors = [{ field: 'expiresAt', message: 'A data precisa estar no futuro.' }]
    await server.answer(1, json({ errors }, 400))

    expect(document.activeElement).toBe(expiryField())
    expect(screen.getByText('A data precisa estar no futuro.')).toBeDefined()
  })

  it('mostra no formulário o erro de um campo que não existe na tela', async () => {
    const server = await renderWithPage(page([]))

    await submitUrl('https://exemplo.com')
    const errors = [{ field: 'body', message: 'Pedido inválido.' }]
    await server.answer(1, json({ errors }, 400))

    expect(screen.getByRole('alert').textContent).toBe('Pedido inválido.')
  })

  it('não cria link com a data pela metade', async () => {
    const server = await renderWithPage(page([]))
    vi.spyOn(expiryField(), 'validity', 'get').mockReturnValue({
      ...expiryField().validity,
      valid: false,
      badInput: true,
    })

    await submitUrl('https://exemplo.com')

    expect(posts(server.calls)).toHaveLength(0)
    expect(screen.getByText('Preencha a data e a hora, ou limpe o campo.')).toBeDefined()
  })

  it('explica o limite da data depois do ano 9999 e envia a data corrigida', async () => {
    const server = await renderWithPage(page([]))
    fireEvent.change(expiryField(), { target: { value: '10000-01-01T00:00' } })

    await submitUrl('https://exemplo.com')

    expect(posts(server.calls)).toHaveLength(0)
    expect(screen.getByText('Informe uma data até o ano 9999.')).toBeDefined()
    expect(document.activeElement).toBe(expiryField())

    fireEvent.change(expiryField(), { target: { value: '2030-01-02T10:30' } })
    await userEvent.click(button('Encurtar'))
    expect(posts(server.calls)).toHaveLength(1)
  })

  it('avisa quando o servidor falha e permite enviar de novo', async () => {
    const server = await renderWithPage(page([]))

    await submitUrl('https://exemplo.com')
    await server.answer(1, json({}, 500))
    expect(screen.getByRole('alert').textContent).toContain('Não foi possível criar o link.')

    await userEvent.click(button('Encurtar'))
    expect(posts(server.calls)).toHaveLength(2)
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('ignora a resposta que chega depois de sair da tela', async () => {
    const server = stubServer()
    const { unmount } = render(<Links />)
    await server.answer(0, page([]))
    await submitUrl('https://exemplo.com')

    unmount()
    await server.answer(1, json(linkJson(), 201))

    expect(server.calls).toHaveLength(2)
  })
})

describe('cópia', () => {
  async function createLink() {
    const server = await renderWithPage(page([]))
    await userEvent.type(screen.getByLabelText(/URL de destino/), 'https://exemplo.com')
    await userEvent.click(button('Encurtar'))
    await server.answer(1, json(linkJson(), 201))
  }

  function stubClipboard(clipboard: Pick<Clipboard, 'writeText'> | undefined) {
    vi.stubGlobal('navigator', Object.create(navigator, { clipboard: { value: clipboard } }))
  }

  it('copia o endereço curto e confirma', async () => {
    await createLink()
    const writeText = vi.fn(() => Promise.resolve())
    stubClipboard({ writeText })

    fireEvent.click(button('Copiar'))

    expect(await screen.findByText('Link copiado.')).toBeDefined()
    expect(writeText).toHaveBeenCalledWith('http://localhost:3000/r/abc123')
  })

  it('sem área de transferência, avisa e deixa o link selecionado', async () => {
    await createLink()
    stubClipboard(undefined)

    fireEvent.click(button('Copiar'))

    expect(await screen.findByText(/Não foi possível copiar/)).toBeDefined()
    expect(getSelection()?.toString()).toBe('http://localhost:3000/r/abc123')
  })
})
