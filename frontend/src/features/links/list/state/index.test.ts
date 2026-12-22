import { expect, it } from 'vitest'
import { changeList, initialList, pendingRequest, type ListEvent, type ListState } from '.'

const firstPage = { links: [], hasNext: true }
const receivedAt = new Date('2026-12-22T12:00:00Z')
const networkError = { _tag: 'NetworkError' } as const

const loaded: ListEvent = { type: 'answered', result: { ok: true, value: firstPage }, receivedAt }
const failed: ListEvent = {
  type: 'answered',
  result: { ok: false, error: networkError },
  receivedAt,
}
const refresh: ListEvent = { type: 'refreshRequested' }

function after(...events: ListEvent[]): ListState {
  return events.reduce(changeList, initialList)
}

it('começa pedindo a primeira página', () => {
  expect(pendingRequest(initialList)).toEqual({ page: 0 })
})

it('mostra a página que chegou e não pede mais nada', () => {
  const state = after(loaded)

  expect(state).toMatchObject({ status: 'ready', shown: { ...firstPage, page: 0, receivedAt } })
  expect(pendingRequest(state)).toBeNull()
})

it('mantém a página visível enquanto busca outra e quando a busca falha', () => {
  const loading = after(loaded, { type: 'pageRequested', page: 1 })
  expect(loading).toMatchObject({ status: 'ready', shown: { page: 0 } })
  expect(pendingRequest(loading)).toEqual({ page: 1 })

  expect(changeList(loading, failed)).toEqual({
    status: 'ready',
    shown: { ...firstPage, page: 0, receivedAt },
    activity: { status: 'failed', page: 1, error: networkError },
  })
})

it('atualiza a página visível, ou repete a página que falhou', () => {
  const secondPage: ListEvent = { type: 'pageRequested', page: 1 }

  expect(pendingRequest(after(loaded, secondPage, loaded, refresh))).toEqual({ page: 1 })
  expect(pendingRequest(after(loaded, secondPage, failed, refresh))).toEqual({ page: 1 })
  expect(pendingRequest(after(failed, refresh))).toEqual({ page: 0 })
})

it('não repete a atualização com uma busca em andamento, mas aceita um pedido novo', () => {
  expect(changeList(initialList, refresh)).toBe(initialList)

  const requestedAgain = after({ type: 'pageRequested', page: 0 })
  expect(pendingRequest(requestedAgain)).not.toBe(pendingRequest(initialList))
})
