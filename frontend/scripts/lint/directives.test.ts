import { globSync, readFileSync } from 'node:fs'
import { expect, it } from 'vitest'

const wideDirective = /(\/\/|\/\*)\s*oxlint-(disable(?!-next-line)|enable)/

it('nenhum arquivo desliga regra além da próxima linha', () => {
  const sources = globSync(['*.ts', 'src/**/*.{ts,tsx}', 'scripts/**/*.ts'], {
    exclude: ['scripts/lint/*.test.ts'],
  })

  expect(sources).toContain('vite.config.ts')
  expect(
    sources.filter((file) => wideDirective.test(readFileSync(file, 'utf8'))),
    'Troque por `oxlint-disable-next-line <regra> -- <motivo>` na linha que precisa da exceção.',
  ).toEqual([])
})
