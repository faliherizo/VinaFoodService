/*
 * Service worker de la tablette (VF-15 ; EF-38, EF-58 ; ADR 0102, 0153) : met en cache la coquille de l'application (index.html,
 * fichiers fingerprintés de Vite, manifeste, icônes) pour qu'elle s'ouvre sans réseau. Il ne met JAMAIS en cache /api, /scim ni
 * /oidc : les données du site ne vivent hors ligne que dans le stockage chiffré (IndexedDB + AES-GCM), jamais dans le cache HTTP
 * en clair. Une nouvelle version remplace l'ancienne à l'activation (cache nommé par version).
 */
const VERSION = "vinafood-coquille-v1";
const COQUILLE = ["/", "/index.html", "/manifest.webmanifest", "/icone.svg", "/icone-192.png", "/icone-512.png"];
const PAGE = "/index.html";
const JAMAIS_EN_CACHE = /^\/(api|scim|oidc)\//;

self.addEventListener("install", (evenement) => {
  evenement.waitUntil(caches.open(VERSION).then((cache) => cache.addAll(COQUILLE)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (evenement) => {
  evenement.waitUntil(caches.keys()
    .then((noms) => Promise.all(noms.filter((nom) => nom !== VERSION).map((nom) => caches.delete(nom))))
    .then(() => self.clients.claim()));
});

function conserver(cle, reponse) {
  if (reponse.ok) void caches.open(VERSION).then((cache) => cache.put(cle, reponse));
}

/** Page de l'application : le réseau d'abord (dernière version), la coquille en cache hors ligne. */
function naviguer(requete) {
  return fetch(requete).then((reponse) => {
    conserver(PAGE, reponse.clone());
    return reponse;
  }).catch(() => caches.match(PAGE));
}

/** Fichier fingerprinté (immuable) : le cache d'abord ; sinon le réseau, puis mis en cache. */
function fichier(requete) {
  return caches.match(requete).then((enCache) => enCache ?? fetch(requete).then((reponse) => {
    conserver(requete, reponse.clone());
    return reponse;
  }));
}

self.addEventListener("fetch", (evenement) => {
  const requete = evenement.request;
  const adresse = new URL(requete.url);
  if (requete.method !== "GET" || adresse.origin !== self.location.origin || JAMAIS_EN_CACHE.test(adresse.pathname)) return;
  if (requete.mode === "navigate") {
    evenement.respondWith(naviguer(requete));
    return;
  }
  evenement.respondWith(fichier(requete));
});
