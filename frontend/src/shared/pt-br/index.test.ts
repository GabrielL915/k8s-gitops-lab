import { expect, it } from 'vitest'
import { formatDateTime, formatInteger } from '.'

it('mostra data e hora locais no formato brasileiro', () => {
  expect(formatDateTime(new Date('2026-12-22T01:05:00Z'))).toBe('21/12/2026, 22:05')
})

it('separa milhares com ponto', () => {
  expect(formatInteger(12345)).toBe('12.345')
})
