import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    proxy: { '/api': 'http://127.0.0.1:8080' },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/testes/preparar.ts',
    // Um fuso diferente do usado na tela: formatação presa ao fuso da máquina falha aqui.
    env: { TZ: 'America/Los_Angeles' },
  },
});
