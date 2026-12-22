import { CreateLink } from './create'
import { LinkList } from './list'
import { useLinkList } from './list/use-link-list'

export function Links() {
  const { state, refresh, showPage } = useLinkList()

  return (
    <>
      <CreateLink onCreated={() => showPage(0)} />
      <LinkList state={state} onRefresh={refresh} onShowPage={showPage} />
    </>
  )
}
