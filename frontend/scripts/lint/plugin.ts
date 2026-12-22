import { relative } from 'node:path'
import type { RuleTester } from 'oxlint/plugins-dev'

type Rule = Parameters<RuleTester['run']>[1]

const justifiedException = /^oxlint-disable-next-line [^\s,]+(, ?[^\s,]+)* -- \S.*$/

const noComments: Rule = {
  meta: {
    messages: {
      comment:
        'Sem comentário. Extraia um nome claro numa função pequena. Se a exceção é inevitável, use `oxlint-disable-next-line <regra> -- <motivo>`.',
    },
  },
  create(context) {
    return {
      Program() {
        for (const comment of context.sourceCode.getAllComments()) {
          if (comment.type !== 'Shebang' && !justifiedException.test(comment.value.trim())) {
            context.report({ loc: comment.loc, messageId: 'comment' })
          }
        }
      },
    }
  },
}

const noBarrel: Rule = {
  meta: {
    messages: {
      barrel:
        'Sem barrel. A implementação fica no `index.ts` da própria pasta. Apague este arquivo e importe cada módulo direto de onde ele é definido.',
    },
  },
  create(context) {
    return {
      Program(program) {
        const exported = program.body.filter((statement) => statement.type !== 'ImportDeclaration')
        const onlyForwards = exported.every(
          (statement) =>
            statement.type === 'ExportAllDeclaration' ||
            (statement.type === 'ExportNamedDeclaration' && statement.declaration === null) ||
            (statement.type === 'ExportDefaultDeclaration' &&
              statement.declaration.type === 'Identifier'),
        )
        if (exported.length > 0 && onlyForwards) {
          context.report({ node: program, messageId: 'barrel' })
        }
      },
    }
  },
}

const looseFiles = ['src/main.tsx', 'src/vite-env.d.ts']
const moduleFilePath = /^src\/.+\/index(\.test)?\.tsx?$/

const moduleFile: Rule = {
  meta: {
    messages: {
      looseFile:
        'Módulo é pasta. Mova para `<camada>/<nome>/index.ts` ou `index.tsx`, com o teste ao lado em `index.test.ts` ou `index.test.tsx`.',
    },
  },
  create(context) {
    return {
      Program(program) {
        const file = relative(context.cwd, context.filename).replaceAll('\\', '/')
        if (!looseFiles.includes(file) && !moduleFilePath.test(file)) {
          context.report({ node: program, messageId: 'looseFile' })
        }
      },
    }
  },
}

export default {
  meta: { name: 'local' },
  rules: {
    'no-comments': noComments,
    'no-barrel': noBarrel,
    'module-file': moduleFile,
  },
}
