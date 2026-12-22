import { expect, it } from 'vitest'
import { afterAnswer } from '.'

it('separa os erros por campo e junta o que a tela não conhece', () => {
  const errors = [
    { field: 'url', message: 'Informe a URL.' },
    { field: 'url', message: 'Use http ou https.' },
    { field: 'expiresAt', message: 'A data já passou.' },
    { field: 'outro', message: 'Pedido inválido.' },
  ]

  expect(afterAnswer({ ok: false, error: { _tag: 'InvalidLink', errors } })).toEqual({
    status: 'rejected',
    messages: {
      url: 'Informe a URL. Use http ou https.',
      expiresAt: 'A data já passou.',
      form: 'Pedido inválido.',
    },
  })
})

it('guarda a falha que não é de campo', () => {
  const error = { _tag: 'NetworkError' } as const

  expect(afterAnswer({ ok: false, error })).toEqual({ status: 'failed', error })
})
