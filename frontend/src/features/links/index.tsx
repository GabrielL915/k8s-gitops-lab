import { LinkList } from './list'
import { useLinkList } from './list/use-link-list'

export function Links() {
  const { state, refresh, showPage } = useLinkList()

  return <LinkList state={state} onRefresh={refresh} onShowPage={showPage} />
}
