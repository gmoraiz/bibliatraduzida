import { defineConfig } from 'astro/config';
import sitemap from '@astrojs/sitemap';
import { buildPwa } from './scripts/pwa.mjs';

function copyEdicoesIntegration() {
  return {
    name: 'copy-edicoes',
    hooks: {
      'astro:build:done': async ({ dir }) => {
        const { cpSync, existsSync } = await import('fs');
        const { fileURLToPath } = await import('url');
        const { join } = await import('path');
        const src = 'edicoes';
        const output = fileURLToPath(dir);
        const dest = join(output, 'edicoes');
        if (existsSync(src)) {
          cpSync(src, dest, { recursive: true });
          console.log('✓ edicoes/ → dist/edicoes/');
        }
        buildPwa(output);
      }
    }
  };
}

function serveEdicoesPlugin() {
  return {
    name: 'serve-edicoes',
    configureServer(server) {
      server.middlewares.use(async (req, res, next) => {
        if (!req.url?.startsWith('/edicoes/')) return next();
        const { statSync, createReadStream } = await import('fs');
        const { join, extname } = await import('path');
        const urlPath = req.url.split('?')[0];
        const filePath = join(process.cwd(), urlPath.slice(1));
        try {
          if (statSync(filePath).isFile()) {
            const ext = extname(filePath);
            const ct = { '.json': 'application/json', '.pdf': 'application/pdf', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg' }[ext] || 'application/octet-stream';
            res.setHeader('Content-Type', ct);
            createReadStream(filePath).pipe(res);
            return;
          }
        } catch (_) {}
        next();
      });
    }
  };
}

export default defineConfig({
  site: 'https://bibliatraduzida.com',
  integrations: [sitemap({ filter: page => !page.endsWith('/leitura/') }), copyEdicoesIntegration()],
  output: 'static',
  trailingSlash: 'ignore',
  vite: {
    plugins: [serveEdicoesPlugin()],
    server: {
      headers: {
        'Cache-Control': 'no-store',
      },
    },
    optimizeDeps: {
      force: true,
    },
  }
});
