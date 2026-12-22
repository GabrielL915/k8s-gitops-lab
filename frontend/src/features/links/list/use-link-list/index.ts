import { useCallback, useEffect, useReducer } from 'react'
import { listLinks } from '../../../../api/links'
import { currentCursor, type PageTrail } from '../page-trail'
import { changeList, initialList, pendingRequest } from '../state'

function useReturnToTab(onReturn: () => void) {
  useEffect(() => {
    function handleVisibility() {
      if (document.visibilityState === 'visible') {
        onReturn()
      }
    }
    document.addEventListener('visibilitychange', handleVisibility)
    return () => document.removeEventListener('visibilitychange', handleVisibility)
  }, [onReturn])
}

export function useLinkList() {
  const [state, dispatch] = useReducer(changeList, initialList)
  const request = pendingRequest(state)

  useEffect(() => {
    if (request === null) {
      return
    }
    let current = true
    void listLinks(currentCursor(request.trail)).then((result) => {
      if (current) {
        dispatch({ type: 'answered', result, receivedAt: new Date() })
      }
    })
    return () => {
      current = false
    }
  }, [request])

  const refresh = useCallback(() => dispatch({ type: 'refreshRequested' }), [])
  const showPage = useCallback((trail: PageTrail) => dispatch({ type: 'pageRequested', trail }), [])

  useReturnToTab(refresh)

  return { state, refresh, showPage }
}
