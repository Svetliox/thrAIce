import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  const isDev = mode === 'development'

  return {
    plugins: [react()],
    server: {
      // Dev-only convenience: proxy API calls to local Spring Boot.
      // Production MUST call the configured API base URL directly.
      ...(isDev
        ? {
            proxy: {
              '/api': {
                target: 'http://localhost:8080',
                changeOrigin: true,
              },
              '/swagger-ui': {
                target: 'http://localhost:8080',
                changeOrigin: true,
              },
              '/api-docs': {
                target: 'http://localhost:8080',
                changeOrigin: true,
              },
            },
          }
        : {}),
    },
  }
})
