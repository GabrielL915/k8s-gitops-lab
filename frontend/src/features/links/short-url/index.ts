export function shortUrl(code: string): string {
  return `${location.origin}/r/${encodeURIComponent(code)}`
}
