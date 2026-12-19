// The distribution task substitutes the asset list and its content digest.
const prefix = 'doi-catalog:' + self.registration.scope + ':';
const cacheName = prefix + '__VERSION__';
const assets = __ASSETS__;

self.addEventListener('install', event => {
    event.waitUntil(caches.open(cacheName).then(cache => cache.addAll(assets)));
});

self.addEventListener('activate', event => {
    event.waitUntil((async () => {
        for (const key of await caches.keys()) {
            if (key.startsWith(prefix) && key !== cacheName) await caches.delete(key);
        }
        await self.clients.claim();
    })());
});

self.addEventListener('fetch', event => {
    const request = event.request;
    if (request.method !== 'GET' || !request.url.startsWith(self.registration.scope)) return;
    event.respondWith((async () => {
        const cache = await caches.open(cacheName);
        const cached = await cache.match(request.mode === 'navigate' ? 'index.html' : request.url);
        return cached || fetch(request);
    })());
});
