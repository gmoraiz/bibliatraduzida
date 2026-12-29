const manifest = '/edicoes/figueiredo-pdfs.json';
const pdf = /^\/edicoes\/figueiredo(?:-original)?\/[a-z0-9-]+\/[a-z0-9-]+\.pdf$/;

function error(status, headers = {}) {
  return new Response(null, { status, headers: { 'Cache-Control': 'no-store', ...headers } });
}

// ASSETS nem sempre informa o comprimento do arquivo. Consultar o inventário
// só nesse caso evita carregar o PDF inteiro para responder a HEAD ou Range.
async function metadata(env, url, headers) {
  const length = Number(headers.get('Content-Length'));
  if (Number.isSafeInteger(length) && length > 0) return length;
  const response = await env.ASSETS.fetch(new URL(manifest, url));
  if (!response.ok) {
    await response.body?.cancel();
    return;
  }
  const info = (await response.json()).files?.[url.pathname];
  if (!Number.isSafeInteger(info?.size) || info.size <= 0) return;
  if (!headers.has('ETag') && info.sha256) headers.set('ETag', '"' + info.sha256 + '"');
  return info.size;
}

function matches(tags, etag, weak = false) {
  if (tags.trim() === '*') return true;
  if (!etag || (!weak && etag.startsWith('W/'))) return false;
  const normalize = tag => weak ? tag.replace(/^W\//, '') : tag;
  return tags.split(',').some(tag => normalize(tag.trim()) === normalize(etag));
}

function precondition(request, headers) {
  const etag = headers.get('ETag');
  const modified = Date.parse(headers.get('Last-Modified'));
  if (request.has('If-Match')) {
    if (!matches(request.get('If-Match'), etag)) return 412;
  } else if (modified > Date.parse(request.get('If-Unmodified-Since'))) return 412;
  if (request.has('If-None-Match')) {
    if (matches(request.get('If-None-Match'), etag, true)) return 304;
  } else if (modified <= Date.parse(request.get('If-Modified-Since'))) return 304;
}

function rangeFor(request, headers, size) {
  const match = /^bytes=(\d*)-(\d*)$/i.exec(request.get('Range') || '');
  // Desconsiderar unidades não suportadas e pedidos multipartes.
  if (!match || !(match[1] || match[2])) return;
  const check = request.get('If-Range');
  if (check && !(check.startsWith('"') && check === headers.get('ETag')) &&
      Date.parse(check) !== Date.parse(headers.get('Last-Modified'))) return;
  const start = match[1] ? Number(match[1]) : Math.max(0, size - Number(match[2]));
  const end = match[1] && match[2] ? Math.min(size - 1, Number(match[2])) : size - 1;
  return { start, end };
}

// Uma faixa de cada vez, com contrapressão. Cancelar a origem assim que o
// último byte solicitado passar, mesmo nos volumes maiores dos Salmos.
function sliceStream(body, start, end) {
  const reader = body.getReader();
  let offset = 0;
  return new ReadableStream({
    async pull(controller) {
      while (offset <= end) {
        const { value, done } = await reader.read();
        if (done) throw new Error('PDF incompleto');
        const from = Math.max(0, start - offset);
        const to = Math.min(value.byteLength, end + 1 - offset);
        offset += value.byteLength;
        if (to <= from) continue;
        controller.enqueue(value.subarray(from, to));
        if (offset > end) {
          controller.close();
          await reader.cancel();
        }
        return;
      }
    },
    cancel(reason) { return reader.cancel(reason); },
  });
}

function withLength(body, size) {
  // Workers calcula Content-Length pelo tipo do stream. Streams arbitrários
  // perdem esse cabeçalho mesmo quando o valor está presente em headers.
  if (typeof FixedLengthStream === 'undefined') return body;
  const { readable, writable } = new FixedLengthStream(size);
  body.pipeTo(writable).catch(() => {}); // A falha também encerra o lado legível.
  return readable;
}

async function serve(request, url, env) {
  const isPdf = url.pathname !== manifest;
  const head = request.method === 'HEAD';
  if (!head && request.method !== 'GET') return error(405, { Allow: 'GET, HEAD' });

  // Buscar a representação completa sem condicionais nem compactação para
  // que a posição de cada byte corresponda à cópia original.
  const asset = await env.ASSETS.fetch(new Request(url, {
    headers: { 'Accept-Encoding': 'identity' },
  }));
  if (asset.status !== 200 || !asset.body || asset.headers.get('Content-Type')?.includes('text/html')) {
    await asset.body?.cancel();
    return error(asset.status === 404 || asset.status === 200 ? 404 : 502);
  }
  const headers = new Headers(asset.headers);
  headers.set('X-Biblia-PDF', 'cloudflare');
  headers.set('Content-Type', isPdf ? 'application/pdf' : 'application/json; charset=utf-8');
  if (isPdf) {
    headers.set('Content-Disposition', 'inline');
    headers.set('Accept-Ranges', 'bytes');
  } else headers.set('Cache-Control', 'no-store');

  const size = isPdf ? await metadata(env, url, headers) : undefined;
  if (isPdf && !size) {
    await asset.body.cancel();
    return error(502);
  }
  if (size) headers.set('Content-Length', String(size));
  const status = precondition(request.headers, headers);
  if (status || head) {
    await asset.body.cancel();
    if (status === 412) return error(412);
    return new Response(null, { status: status ?? 200, headers });
  }

  const range = isPdf && rangeFor(request.headers, headers, size);
  if (range) {
    const { start, end } = range;
    if (start > end || start >= size) {
      await asset.body.cancel();
      return error(416, { 'Content-Range': 'bytes */' + size });
    }
    const length = end - start + 1;
    headers.set('Content-Range', 'bytes ' + start + '-' + end + '/' + size);
    headers.set('Content-Length', String(length));
    return new Response(withLength(sliceStream(asset.body, start, end), length), { status: 206, headers });
  }
  const body = size && !asset.headers.has('Content-Length') ? withLength(asset.body, size) : asset.body;
  return new Response(body, { headers });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname !== manifest && !pdf.test(url.pathname)) {
      // Na rota de produção, JSONs e fotos continuam no GitHub Pages.
      // Em wrangler dev, não reenviar a requisição ao próprio servidor.
      return url.hostname === 'bibliatraduzida.com' ? fetch(request) : error(404);
    }
    try {
      return await serve(request, url, env);
    } catch {
      return error(502);
    }
  },
};
