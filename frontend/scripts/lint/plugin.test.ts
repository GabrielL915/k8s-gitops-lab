import { RuleTester } from 'oxlint/plugins-dev'
import { describe, it } from 'vitest'
import plugin from './plugin'

RuleTester.describe = describe
RuleTester.it = it

const tester = new RuleTester({
  languageOptions: { sourceType: 'module', parserOptions: { lang: 'tsx' } },
})

tester.run('no-comments', plugin.rules['no-comments'], {
  valid: [
    'export const url = "http://localhost"',
    '#!/usr/bin/env node\nexport const value = 1',
    '// oxlint-disable-next-line eslint/curly -- código gerado\nexport const value = 1',
    '// oxlint-disable-next-line eslint/curly, eslint/eqeqeq -- código gerado\nexport const value = 1',
    'export const view = <p>{/* oxlint-disable-next-line eslint/curly -- código gerado */}</p>',
  ],
  invalid: [
    { code: '// explica', errors: [{ messageId: 'comment' }] },
    { code: '/** documenta */\nexport const value = 1', errors: [{ messageId: 'comment' }] },
    { code: 'export const view = <p>{/* explica */}</p>', errors: [{ messageId: 'comment' }] },
    { code: '// @ts-expect-error', errors: [{ messageId: 'comment' }] },
    { code: '// oxlint-disable-next-line', errors: [{ messageId: 'comment' }] },
    { code: '// oxlint-disable-next-line -- motivo', errors: [{ messageId: 'comment' }] },
    { code: '// oxlint-disable-next-line eslint/curly', errors: [{ messageId: 'comment' }] },
    { code: '// oxlint-disable-next-line eslint/curly -- ', errors: [{ messageId: 'comment' }] },
    {
      code: '/* oxlint-disable-next-line eslint/curly -- motivo\nmais texto */',
      errors: [{ messageId: 'comment' }],
    },
  ],
})

tester.run('no-barrel', plugin.rules['no-barrel'], {
  valid: [
    'export const value = 1',
    "import { value } from './value'\nexport const double = value * 2",
    "export * from './value'\nexport const other = 1",
    "import './global.css'",
    'export default function Page() {\n  return null\n}',
    '',
  ],
  invalid: [
    { code: "export * from './value'", errors: [{ messageId: 'barrel' }] },
    { code: "export { value } from './value'", errors: [{ messageId: 'barrel' }] },
    { code: "export type { Value } from './value'", errors: [{ messageId: 'barrel' }] },
    {
      code: "import { value } from './value'\nexport { value }",
      errors: [{ messageId: 'barrel' }],
    },
    {
      code: "import value from './value'\nexport default value",
      errors: [{ messageId: 'barrel' }],
    },
  ],
})

tester.run('module-file', plugin.rules['module-file'], {
  valid: [
    'src/main.tsx',
    'src/vite-env.d.ts',
    'src/config/index.ts',
    'src/routes/home/index.tsx',
    'src/routes/home/index.test.tsx',
    'src/features/shorten/state/index.ts',
  ].map((filename) => ({ filename, code: 'export const value = 1' })),
  invalid: [
    'src/index.ts',
    'src/routes/home/Home.tsx',
    'src/routes/home/home.test.tsx',
    'src/shared/text/index.js',
    'src/features/main.tsx',
  ].map((filename) => ({
    filename,
    code: 'export const value = 1',
    errors: [{ messageId: 'looseFile' }],
  })),
})
