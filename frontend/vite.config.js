import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    // In sviluppo le API vengono inoltrate a Spring Boot, come fa Nginx in produzione.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
