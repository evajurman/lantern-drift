// Network first, so a push to GitHub shows up on the next open; the cache covers offline use.
const CACHE = 'lantern-drift-v1';
const FILES = ['./', 'music/', 'manifest.webmanifest', 'icons/icon-192.png', 'icons/icon-512.png'];
const FONTS = ['https://fonts.googleapis.com', 'https://fonts.gstatic.com'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil((async () => {
    // other apps on the same github.io address have caches too: only clear our own
    for (const k of await caches.keys()) if (k.startsWith('lantern-drift-') && k !== CACHE) await caches.delete(k);
    await caches.delete('lantern-try'); // left over from an older way of testing
    await self.clients.claim();
  })());
});
self.addEventListener('fetch', e => {
  const url = new URL(e.request.url);
  if (e.request.method !== 'GET' || !(url.origin === location.origin || FONTS.includes(url.origin))) return;
  if (url.pathname.endsWith('/build.txt')) return; // the version number always comes straight from the server
  e.respondWith((async () => {
    const cache = await caches.open(CACHE);
    try {
      const res = await (e.request.mode === 'navigate' ? fetch(e.request.url, { cache: 'no-cache' }) : fetch(e.request)); // ask whether the page itself has changed, every time
      if (res.ok || res.type === 'opaque') e.waitUntil(cache.put(e.request, res.clone()));
      return res;
    } catch (err) {
      const hit = await cache.match(e.request, { ignoreSearch: url.origin === location.origin });
      if (hit) return hit;
      throw err;
    }
  })());
});
