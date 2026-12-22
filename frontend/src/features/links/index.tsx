import { CreateLink } from './create'
import { LinkList } from './list'
import { firstPage } from './list/page-trail'
import { useLinkList } from './list/use-link-list'

export function Links() {
  const { state, refresh, showPage } = useLinkList()

  return (
    <>
      <CreateLink onCreated={() => showPage(firstPage)} />
      <LinkList state={state} onRefresh={refresh} onShowPage={showPage} />
    </>
  )
}
