import { defineConfig } from 'astro/config';
import sitemap from '@astrojs/sitemap';
import { buildPwa } from './scripts/pwa.mjs';
import { createLastmodSerializer } from './scripts/sitemap.mjs';
import { copyEditions, keyPattern } from './scripts/pdfs.mjs';

function copyEdicoesIntegration() {
  return {
    name: 'copy-edicoes',
    hooks: {
      'astro:build:done': async ({ dir }) => {
        const { fileURLToPath } = await import('url');
        const output = fileURLToPath(dir);
        await copyEditions(process.cwd(), output, process.env.BIBLIA_PDFS || 'local');
        buildPwa(output, process.cwd());
      }
    }
  };
}

function serveEdicoesPlugin() {
  return {
    name: 'serve-edicoes',
    configureServer(server) {
      server.middlewares.use(async (req, res, next) => {
        const urlPath = req.url?.split('?')[0] || '';
        const pdf = keyPattern.test(urlPath);
        if (!pdf && !urlPath.startsWith('/edicoes/')) return next();
        const { statSync, createReadStream } = await import('fs');
        const { join, extname } = await import('path');
        const filePath = pdf ? join('edicoes', urlPath.slice('/pdfs/'.length)) : urlPath.slice(1);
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
  integrations: [sitemap({
    filter: page => !page.endsWith('/leitura/'),
    serialize: createLastmodSerializer(),
  }), copyEdicoesIntegration()],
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
