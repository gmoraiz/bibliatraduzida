let connection;

function database() {
  if (!connection) {
    connection = new Promise((resolve, reject) => {
      const request = indexedDB.open('biblia-traduzida-textos', 1);
      request.onupgradeneeded = () => {
        request.result.createObjectStore('files');
        request.result.createObjectStore('books', { keyPath: 'id' });
      };
      request.onerror = () => reject(request.error);
      request.onsuccess = () => {
        const db = request.result;
        db.onclose = () => { connection = null; };
        db.onversionchange = () => { db.close(); connection = null; };
        resolve(db);
      };
    }).catch(error => { connection = null; throw error; });
  }
  return connection;
}

// Enfileira todos os pedidos antes de devolver o controle ao navegador.
async function transaction(mode, run) {
  const db = await database();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(['files', 'books'], mode);
    tx.onabort = () => reject(tx.error || new Error('Gravação interrompida'));
    try {
      const requests = run(tx.objectStore('files'), tx.objectStore('books'));
      tx.oncomplete = () => resolve(requests?.map(req => req.result));
    } catch (error) {
      tx.abort();
      reject(error);
    }
  });
}

export const readFiles = paths => transaction('readonly', files => paths.map(path => files.get(path)));

export async function inventory() {
  const [books, paths] = await transaction('readonly', (files, books) => [books.getAll(), files.getAllKeys()]);
  const present = new Set(paths);
  return new Map(books.filter(book => book.paths.every(path => present.has(path))).map(book => [book.id, book]));
}

export function removeTexts() {
  return transaction('readwrite', (files, books) => {
    files.clear();
    books.clear();
  });
}

export async function signature(bytes) {
  const hash = await crypto.subtle.digest('SHA-256', bytes);
  return Array.from(new Uint8Array(hash, 0, 12), n => n.toString(16).padStart(2, '0')).join('');
}

export async function savePackage(pack, bytes, previous, signal) {
  if (bytes.byteLength !== pack.size || await signature(bytes) !== pack.revision) {
    throw new Error('Pacote inválido');
  }
  const stream = new Blob([bytes]).stream().pipeThrough(new DecompressionStream('gzip'));
  const data = await new Response(stream).json();
  const paths = Object.keys(pack.files);
  const encoder = new TextEncoder();
  await Promise.all(paths.map(async path => {
    if (typeof data[path] !== 'string' || await signature(encoder.encode(data[path])) !== pack.files[path]) {
      throw new Error('Texto inválido');
    }
    JSON.parse(data[path]);
  }));
  signal.throwIfAborted();
  await transaction('readwrite', (files, books) => {
    for (const path of previous?.paths || []) {
      if (!Object.hasOwn(pack.files, path)) files.delete(path);
    }
    for (const path of paths) files.put(data[path], path);
    books.put({ id: pack.id, revision: pack.revision, paths });
  });
}
