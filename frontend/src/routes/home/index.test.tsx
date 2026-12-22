import { render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { Home } from '.'

it('mostra o título do produto', () => {
  vi.stubGlobal('fetch', () => new Promise<Response>(() => {}))

  render(<Home />)

  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Encurtador de links')
})
