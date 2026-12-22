import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { Home } from '.'

it('mostra o título do produto', () => {
  render(<Home />)

  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Encurtador de links')
})
