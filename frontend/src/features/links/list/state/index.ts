import type { LinkPage, RequestError, Result } from '../../../../api/links'
import { firstPage, type PageTrail } from '../page-trail'

export type PageRequest = { readonly trail: PageTrail }

type Loading = { readonly status: 'loading'; readonly request: PageRequest }

type Failed = {
  readonly status: 'failed'
  readonly trail: PageTrail
  readonly error: RequestError
}

export type ListActivity = { readonly status: 'idle' } | Loading | Failed

export type ShownPage = LinkPage & { readonly trail: PageTrail; readonly receivedAt: Date }

export type ListState =
  | Loading
  | Failed
  | { readonly status: 'ready'; readonly shown: ShownPage; readonly activity: ListActivity }

type Answered = {
  readonly type: 'answered'
  readonly result: Result<LinkPage, RequestError>
  readonly receivedAt: Date
}

export type ListEvent =
  | { readonly type: 'pageRequested'; readonly trail: PageTrail }
  | { readonly type: 'refreshRequested' }
  | Answered

export const initialList: ListState = { status: 'loading', request: { trail: firstPage } }

function activityOf(state: ListState): ListActivity {
  return state.status === 'ready' ? state.activity : state
}

export function pendingRequest(state: ListState): PageRequest | null {
  const activity = activityOf(state)
  return activity.status === 'loading' ? activity.request : null
}

function withActivity(state: ListState, activity: Loading | Failed): ListState {
  return state.status === 'ready' ? { ...state, activity } : activity
}

function requestPage(state: ListState, trail: PageTrail): ListState {
  return withActivity(state, { status: 'loading', request: { trail } })
}

function requestAgain(state: ListState): ListState {
  const activity = activityOf(state)
  switch (activity.status) {
    case 'loading':
      return state
    case 'failed':
      return requestPage(state, activity.trail)
    case 'idle':
      return state.status === 'ready' ? requestPage(state, state.shown.trail) : state
  }
}

function receiveAnswer(state: ListState, { result, receivedAt }: Answered): ListState {
  const request = pendingRequest(state)
  if (request === null) {
    return state
  }
  if (!result.ok) {
    return withActivity(state, { status: 'failed', trail: request.trail, error: result.error })
  }
  return {
    status: 'ready',
    shown: { ...result.value, trail: request.trail, receivedAt },
    activity: { status: 'idle' },
  }
}

export function changeList(state: ListState, event: ListEvent): ListState {
  switch (event.type) {
    case 'pageRequested':
      return requestPage(state, event.trail)
    case 'refreshRequested':
      return requestAgain(state)
    case 'answered':
      return receiveAnswer(state, event)
  }
}
