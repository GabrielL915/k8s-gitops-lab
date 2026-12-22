import { spawnSync } from 'node:child_process'
import {
  cpSync,
  mkdirSync,
  mkdtempSync,
  rmSync,
  symlinkSync,
  unlinkSync,
  writeFileSync,
} from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join, resolve } from 'node:path'
import { afterAll, describe, expect, it } from 'vitest'

type Finding = { file: string; line: number; rule: string }

type OxlintReport = {
  diagnostics: { code: string; filename: string; labels: { span: { line: number } }[] }[]
}

const layers = {
  config: '../../config/env',
  api: '../../api/links',
  shared: '../../shared/text',
  components: '../../components/button',
  features: '../../features/shorten',
  routes: '../../routes/home',
}

type Layer = keyof typeof layers

const layerNames: Layer[] = ['config', 'api', 'shared', 'components', 'features', 'routes']

const allowedImports: Record<Layer | 'main', Layer[]> = {
  config: ['config'],
  api: ['api', 'config'],
  shared: ['shared'],
  components: ['components', 'shared'],
  features: ['features', 'components', 'shared', 'api', 'config'],
  routes: ['routes', 'features'],
  main: ['routes'],
}

const importEveryLayer = layerNames.map((layer) => `import '${layers[layer]}'`).join('\n')

const modules = Object.values(layers).map((path) => path.replace('../../', 'src/'))

const project: Record<string, string> = {
  ...Object.fromEntries(modules.map((path) => [`${path}/index.ts`, 'export const value = 1'])),
  ...Object.fromEntries(
    layerNames.map((layer) => [`src/${layer}/matrix/index.ts`, importEveryLayer]),
  ),
  'src/main.tsx': `${importEveryLayer.replaceAll('../../', './')}\nimport './global.css'`,
  'src/global.css': '',
  'src/vite-env.d.ts': 'interface ViteTypeOptions { strictImportMetaEnv: unknown }',
}

const cases: { name: string; file: string; code: string; rules: string[] }[] = [
  {
    name: 'import dinâmico também respeita as camadas',
    file: 'src/routes/dynamic/index.ts',
    code: "export const load = () => import('../../api/links')",
    rules: ['boundaries/dependencies'],
  },
  {
    name: 'import de tipo também respeita as camadas',
    file: 'src/shared/types/index.ts',
    code: "import type { value } from '../../api/links'\nexport type Value = typeof value",
    rules: ['boundaries/dependencies'],
  },
  {
    name: 'src não importa arquivo de fora de src',
    file: 'src/features/outside/index.ts',
    code: "import manifest from '../../../package.json'\nexport const name = manifest.name",
    rules: ['boundaries/dependencies'],
  },
  {
    name: 'pasta fora das camadas',
    file: 'src/hooks/use-links/index.ts',
    code: 'export const value = 1',
    rules: ['boundaries/no-unknown-files'],
  },
  {
    name: 'arquivo na raiz da camada',
    file: 'src/api/index.ts',
    code: 'export const value = 1',
    rules: ['boundaries/no-unknown-files'],
  },
  {
    name: 'arquivo solto na raiz de src',
    file: 'src/util.ts',
    code: 'export const value = 1',
    rules: ['boundaries/no-unknown-files', 'local/module-file'],
  },
  {
    name: 'arquivo solto dentro de um módulo',
    file: 'src/features/loose/helper.ts',
    code: 'export const value = 1',
    rules: ['local/module-file'],
  },
  {
    name: 'JavaScript em src',
    file: 'src/shared/legacy/index.js',
    code: 'export const value = 1',
    rules: ['local/module-file'],
  },
  {
    name: 'barrel',
    file: 'src/features/barrel/index.ts',
    code: "export * from '../shorten'",
    rules: ['local/no-barrel'],
  },
  {
    name: 'comentário',
    file: 'src/shared/comment/index.ts',
    code: '// explica\nexport const value = 1',
    rules: ['local/no-comments'],
  },
  {
    name: 'exceção com motivo',
    file: 'src/shared/exception/index.ts',
    code: '// oxlint-disable-next-line typescript/no-explicit-any -- a lib não exporta o tipo\nexport const value: any = 1',
    rules: [],
  },
  {
    name: 'exceção sem motivo',
    file: 'src/shared/unjustified/index.ts',
    code: '// oxlint-disable-next-line typescript/no-explicit-any\nexport const value: any = 1',
    rules: ['local/no-comments'],
  },
  {
    name: 'eslint-disable não desliga nada',
    file: 'src/shared/eslint-disable/index.ts',
    code: '/* eslint-disable */\nexport const value: any = 1',
    rules: ['local/no-comments', 'typescript/no-explicit-any'],
  },
  {
    name: 'fetch fora de api',
    file: 'src/features/fetch/index.ts',
    code: "export const load = () => fetch('/links')",
    rules: ['eslint/no-restricted-globals'],
  },
  {
    name: 'window.fetch fora de api',
    file: 'src/features/window-fetch/index.ts',
    code: "export const load = () => window.fetch('/links')",
    rules: ['eslint/no-restricted-globals'],
  },
  {
    name: 'globalThis.fetch fora de api',
    file: 'src/features/global-fetch/index.ts',
    code: "export const load = () => globalThis.fetch('/links')",
    rules: ['eslint/no-restricted-globals'],
  },
  {
    name: 'XMLHttpRequest fora de api',
    file: 'src/features/xhr/index.ts',
    code: 'export const request = () => new XMLHttpRequest()',
    rules: ['eslint/no-restricted-globals'],
  },
  {
    name: 'axios fora de api',
    file: 'src/features/axios/index.ts',
    code: "import axios from 'axios'\nexport const load = () => axios.get('/links')",
    rules: ['eslint/no-restricted-imports'],
  },
  {
    name: 'rede dentro de api',
    file: 'src/api/network/index.ts',
    code: "import axios from 'axios'\nexport const load = () => [fetch('/links'), axios.get('/links')]",
    rules: [],
  },
  {
    name: 'import.meta.env fora de config',
    file: 'src/api/env/index.ts',
    code: 'export const mode = import.meta.env.MODE',
    rules: ['eslint/no-restricted-properties'],
  },
  {
    name: 'import.meta.env desestruturado fora de config',
    file: 'src/api/env-destructured/index.ts',
    code: 'const { env } = import.meta\nexport const mode = env.MODE',
    rules: ['eslint/no-restricted-properties'],
  },
  {
    name: 'import.meta.env dentro de config',
    file: 'src/config/mode/index.ts',
    code: 'export const mode = import.meta.env.MODE',
    rules: [],
  },
  {
    name: 'hook condicional',
    file: 'src/components/conditional-hook/index.tsx',
    code: "import { useState } from 'react'\nexport function Panel({ open }: { open: boolean }) {\n  if (open) {\n    useState(0)\n  }\n  return null\n}",
    rules: ['react-hooks/rules-of-hooks'],
  },
  {
    name: 'dependência esquecida no efeito',
    file: 'src/components/missing-dependency/index.tsx',
    code: "import { useEffect } from 'react'\nexport function Title({ text }: { text: string }) {\n  useEffect(() => {\n    document.title = text\n  }, [])\n  return null\n}",
    rules: ['react-hooks/exhaustive-deps'],
  },
  {
    name: 'if sem chaves',
    file: 'src/shared/curly/index.ts',
    code: 'export function sign(value: number) {\n  if (value < 0) return -1\n  return 1\n}',
    rules: ['eslint/curly'],
  },
  {
    name: 'any explícito',
    file: 'src/shared/any/index.ts',
    code: 'export const value: any = 1',
    rules: ['typescript/no-explicit-any'],
  },
  {
    name: 'asserção de não nulo',
    file: 'src/shared/non-null/index.ts',
    code: 'export const first = (values: string[]) => values[0]!',
    rules: ['typescript/no-non-null-assertion'],
  },
]

const root = mkdtempSync(join(tmpdir(), 'frontend-lint-'))
const linkedModules = join(root, 'node_modules')

afterAll(() => {
  unlinkSync(linkedModules)
  rmSync(root, { recursive: true })
})

function createProject() {
  for (const path of ['.oxlintrc.json', 'package.json', 'scripts']) {
    cpSync(path, join(root, path), { recursive: true })
  }
  symlinkSync(resolve('node_modules'), linkedModules, 'junction')
  const files = { ...project, ...Object.fromEntries(cases.map(({ file, code }) => [file, code])) }
  for (const [file, code] of Object.entries(files)) {
    mkdirSync(dirname(join(root, file)), { recursive: true })
    writeFileSync(join(root, file), code)
  }
}

function lintProject(): Finding[] {
  const oxlint = resolve('node_modules/oxlint/bin/oxlint')
  const { stdout } = spawnSync(process.execPath, [oxlint, '--format=json', 'src'], {
    cwd: root,
    encoding: 'utf8',
  })
  const report = JSON.parse(stdout) as OxlintReport
  return report.diagnostics.map(({ code, filename, labels }) => ({
    file: filename.replaceAll('\\', '/'),
    line: labels[0]?.span.line ?? 0,
    rule: code.replace(/^(.+)\((.+)\)$/, '$1/$2'),
  }))
}

createProject()
const findings = lintProject()

function findingsIn(file: string) {
  return findings.filter((finding) => finding.file === file)
}

describe('camadas', () => {
  it.each(Object.entries(allowedImports))('%s só importa %j', (from, allowed) => {
    const file = from === 'main' ? 'src/main.tsx' : `src/${from}/matrix/index.ts`

    const blocked = findingsIn(file).map(({ line, rule }) => [layerNames[line - 1], rule])

    expect(blocked).toEqual(
      layerNames
        .filter((layer) => !allowed.includes(layer))
        .map((layer) => [layer, 'boundaries/dependencies']),
    )
  })

  it('módulos válidos passam', () => {
    const valid = [...modules.map((path) => `${path}/index.ts`), 'src/vite-env.d.ts']

    expect(valid.flatMap(findingsIn)).toEqual([])
  })
})

describe('regras', () => {
  it.each(cases)('$name → $rules', ({ file, rules }) => {
    expect(
      findingsIn(file)
        .map(({ rule }) => rule)
        .toSorted(),
    ).toEqual(rules)
  })
})
