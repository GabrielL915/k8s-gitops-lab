import { expect, it } from 'vitest'
import { changeList, initialList, pendingRequest, type ListEvent, type ListState } from '.'

const page = { links: [], nextCursor: 40 }
const receivedAt = new Date('2026-12-22T12:00:00Z')
const networkError = { _tag: 'NetworkError' } as const

const loaded: ListEvent = { type: 'answered', result: { ok: true, value: page }, receivedAt }
const failed: ListEvent = {
  type: 'answered',
  result: { ok: false, error: networkError },
  receivedAt,
}
const refresh: ListEvent = { type: 'refreshRequested' }
const openSecondPage: ListEvent = { type: 'pageRequested', trail: [40] }

function after(...events: ListEvent[]): ListState {
  return events.reduce(changeList, initialList)
}

it('começa pedindo a primeira página', () => {
  expect(pendingRequest(initialList)).toEqual({ trail: [] })
})

it('mostra a página que chegou e não pede mais nada', () => {
  const state = after(loaded)

  expect(state).toMatchObject({ status: 'ready', shown: { ...page, trail: [], receivedAt } })
  expect(pendingRequest(state)).toBeNull()
})

it('mantém a página visível enquanto busca outra e quando a busca falha', () => {
  const loading = after(loaded, openSecondPage)
  expect(loading).toMatchObject({ status: 'ready', shown: { trail: [] } })
  expect(pendingRequest(loading)).toEqual({ trail: [40] })

  expect(changeList(loading, failed)).toEqual({
    status: 'ready',
    shown: { ...page, trail: [], receivedAt },
    activity: { status: 'failed', trail: [40], error: networkError },
  })
})

it('atualiza a página visível, ou repete a página que falhou', () => {
  expect(pendingRequest(after(loaded, openSecondPage, loaded, refresh))).toEqual({ trail: [40] })
  expect(pendingRequest(after(loaded, openSecondPage, failed, refresh))).toEqual({ trail: [40] })
  expect(pendingRequest(after(failed, refresh))).toEqual({ trail: [] })
})

it('não repete a atualização com uma busca em andamento, mas aceita um pedido novo', () => {
  expect(changeList(initialList, refresh)).toBe(initialList)

  const requestedAgain = after({ type: 'pageRequested', trail: [] })
  expect(pendingRequest(requestedAgain)).not.toBe(pendingRequest(initialList))
})
