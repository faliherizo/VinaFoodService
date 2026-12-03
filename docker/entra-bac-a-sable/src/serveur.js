import { readFileSync } from "node:fs";
import { createServer } from "node:http";
import { EntraSimule } from "./application.js";

if (process.env.NODE_ENV === "production") throw new Error("Bac à sable d'essai : jamais en production.");
const HOTES = new Set((process.env.ENTRA_HOTES ?? "localhost:8126,127.0.0.1:8080,entra-bac-a-sable:8080").split(","));
const TAILLE_MAXIMALE = 16_384;

async function lire(requete) {
  let texte = "";
  for await (const morceau of requete) {
    texte += morceau;
    if (texte.length > TAILLE_MAXIMALE) throw new RangeError("corps trop grand");
  }
  return new URLSearchParams(texte);
}

export function creerServeur(entra, hotes = HOTES) {
  return createServer(async (requete, reponse) => {
    try {
      if (!hotes.has(requete.headers.host)) { reponse.writeHead(421).end(); return; }
      const rendu = await entra.traiter({ methode: requete.method, url: new URL(requete.url, `http://${requete.headers.host}`),
        corps: await lire(requete), origine: requete.headers.origin });
      const entetes = { "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff" };
      if (rendu.vers) entetes.Location = rendu.vers;
      if (rendu.cors) Object.assign(entetes, { "Access-Control-Allow-Origin": rendu.cors, "Access-Control-Allow-Methods": "POST, OPTIONS", "Access-Control-Allow-Headers": "content-type", Vary: "Origin" });
      if (rendu.json) entetes["Content-Type"] = "application/json; charset=utf-8";
      if (rendu.html) Object.assign(entetes, { "Content-Type": "text/html; charset=utf-8", "Content-Security-Policy": "default-src 'none'; frame-ancestors 'none'" });
      reponse.writeHead(rendu.statut, entetes).end(rendu.html ?? (rendu.json ? JSON.stringify(rendu.json) : ""));
    } catch (erreur) {
      reponse.writeHead(erreur instanceof RangeError ? 413 : 400).end();
    }
  });
}

if (import.meta.filename === process.argv[1]) {
  const donnees = JSON.parse(readFileSync(new URL("../repertoires.json", import.meta.url), "utf8"));
  creerServeur(new EntraSimule(donnees)).listen(8080);
}
