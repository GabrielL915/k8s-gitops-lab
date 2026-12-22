export type PageTrail = readonly number[]

type PageNeighbors = { readonly previous: PageTrail | null; readonly next: PageTrail | null }

export const firstPage: PageTrail = []

export function currentCursor(trail: PageTrail): number | null {
  return trail.at(-1) ?? null
}

export function pageNumber(trail: PageTrail): number {
  return trail.length + 1
}

export function neighborsOf(trail: PageTrail, nextCursor: number | null): PageNeighbors {
  return {
    previous: trail.length === 0 ? null : trail.slice(0, -1),
    next: nextCursor === null ? null : [...trail, nextCursor],
  }
}

export function isSamePage(one: PageTrail, other: PageTrail): boolean {
  return currentCursor(one) === currentCursor(other)
}
