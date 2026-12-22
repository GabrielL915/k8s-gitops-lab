import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

const localApi = 'http://localhost:8081'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '^/api/': localApi, '^/r/': localApi },
  },
  test: {
    projects: [
      {
        extends: true,
        test: {
          name: 'app',
          env: { TZ: 'America/Sao_Paulo' },
          unstubGlobals: true,
          environment: 'jsdom',
          include: ['src/**/*.test.{ts,tsx}'],
          setupFiles: ['scripts/test/setup.ts'],
        },
      },
      {
        extends: true,
        test: {
          name: 'lint',
          environment: 'node',
          include: ['scripts/**/*.test.ts'],
        },
      },
    ],
  },
})
