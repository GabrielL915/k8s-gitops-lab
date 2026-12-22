import { useCallback, useEffect, useReducer } from 'react'
import { listLinks } from '../../../../api/links'
import { changeList, initialList, pendingRequest } from '../state'

function useReturnToTab(onReturn: () => void) {
  useEffect(() => {
    function handleVisibility() {
      if (document.visibilityState === 'visible') {
        onReturn()
      }
    }
    window.addEventListener('focus', onReturn)
    document.addEventListener('visibilitychange', handleVisibility)
    return () => {
      window.removeEventListener('focus', onReturn)
      document.removeEventListener('visibilitychange', handleVisibility)
    }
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
    void listLinks(request.page).then((result) => {
      if (current) {
        dispatch({ type: 'answered', result, receivedAt: new Date() })
      }
    })
    return () => {
      current = false
    }
  }, [request])

  const refresh = useCallback(() => dispatch({ type: 'refreshRequested' }), [])
  const showPage = useCallback((page: number) => dispatch({ type: 'pageRequested', page }), [])

  useReturnToTab(refresh)

  return { state, refresh, showPage }
}
