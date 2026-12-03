import assert from "node:assert/strict";
import { createHash, createPublicKey, verify } from "node:crypto";
import { readFileSync } from "node:fs";
import { beforeEach, test } from "node:test";
import { EntraSimule } from "../src/application.js";

const DONNEES = JSON.parse(readFileSync(new URL("../repertoires.json", import.meta.url), "utf8"));
const [A, B] = DONNEES.repertoires;
const CLIENT = A.applications[0];
const API = A.applications[1];
const VERIFICATEUR = "v".repeat(64);
const ETENDUE_API = `api://${API.clientId}/${API.etendue}`;
const ORIGINE = "http://localhost:5196";
let instant;
let entra;

beforeEach(() => { instant = 1_770_000_000_000; entra = new EntraSimule(DONNEES, () => instant); });

const demande = (plus = {}) => new URLSearchParams({ client_id: CLIENT.clientId, response_type: "code", redirect_uri: CLIENT.redirections[0], state: "etat", nonce: "n-1",
  scope: `openid profile offline_access ${ETENDUE_API}`, code_challenge_method: "S256", code_challenge: createHash("sha256").update(VERIFICATEUR).digest("base64url"), ...plus });
const appeler = (methode, chemin, corps = new URLSearchParams(), tid = A.tid) => entra.traiter({ methode, url: new URL(`http://localhost:8126/${tid}${chemin}`), corps, origine: ORIGINE });
const retour = (reponse) => new URL(reponse.vers).searchParams;
const choisir = async (compte = A.comptes[0], plus = {}) => retour(await appeler("POST", "/oauth2/v2.0/authorize", demande({ compte: compte.oid, ...plus })));
const jetons = async (code, plus = {}) => appeler("POST", "/oauth2/v2.0/token", new URLSearchParams({ client_id: CLIENT.clientId, grant_type: "authorization_code", code,
  redirect_uri: CLIENT.redirections[0], code_verifier: VERIFICATEUR, ...plus }));
const contenu = (jeton, partie = 1) => JSON.parse(Buffer.from(jeton.split(".")[partie], "base64url"));
const essai = (chemin, champs) => entra.traiter({ methode: "POST", url: new URL(`http://localhost:8126/_essai/${chemin}`), corps: new URLSearchParams(champs) });

async function signatureValide(jeton) {
  const { keys } = (await appeler("GET", "/discovery/v2.0/keys")).json;
  const cle = keys.find(({ kid }) => kid === contenu(jeton, 0).kid);
  if (cle === undefined) return false;
  const [entete, corps, signature] = jeton.split(".");
  return verify("RSA-SHA256", Buffer.from(`${entete}.${corps}`), createPublicKey({ key: cle, format: "jwk" }), Buffer.from(signature, "base64url"));
}

test("la découverte publie un émetteur propre au répertoire, terminé par /v2.0", async () => {
  const { json } = await appeler("GET", "/v2.0/.well-known/openid-configuration");
  assert.equal(json.issuer, `http://localhost:8126/${A.tid}/v2.0`);
  assert.deepEqual(json.subject_types_supported, ["pairwise"]);
});

test("le flux complet émet un jeton d'accès v2 de l'API, vérifiable par les clés publiées", async () => {
  const { json } = await jetons((await choisir()).get("code"));
  const acces = contenu(json.access_token);
  assert.equal(acces.aud, API.clientId);
  assert.equal(acces.iss, `http://localhost:8126/${A.tid}/v2.0`);
  assert.equal(acces.oid, A.comptes[0].oid);
  assert.equal(acces.tid, A.tid);
  assert.equal(acces.ver, "2.0");
  assert.equal(acces.scp, API.etendue);
  assert.equal(acces.locataire, undefined);
  assert.ok(json.expires_in >= 3600 && json.expires_in <= 5400);
  assert.equal(await signatureValide(json.access_token), true);
});

test("le sujet est propre à l'application, l'oid est commun ; le nonce est rendu", async () => {
  const { json } = await jetons((await choisir()).get("code"));
  const identite = contenu(json.id_token);
  const acces = contenu(json.access_token);
  assert.notEqual(identite.sub, acces.sub);
  assert.equal(identite.oid, acces.oid);
  assert.equal(identite.aud, CLIENT.clientId);
  assert.equal(identite.nonce, "n-1");
});

test("sans étendue d'API, le jeton d'accès vise Graph et n'est pas vérifiable", async () => {
  const { json } = await jetons((await choisir(A.comptes[0], { scope: "openid" })).get("code"));
  assert.equal(contenu(json.access_token).aud, "00000003-0000-0000-c000-000000000000");
  assert.equal(await signatureValide(json.access_token), false);
  assert.equal(json.refresh_token, undefined);
});

test("un code ne sert qu'une fois et expire après une minute", async () => {
  const code = (await choisir()).get("code");
  assert.equal((await jetons(code)).statut, 200);
  assert.equal((await jetons(code)).json.error, "invalid_grant");
  const tardif = (await choisir()).get("code");
  instant += 61_000;
  assert.equal((await jetons(tardif)).json.error, "invalid_grant");
});

test("un vérificateur PKCE faux est refusé au format d'erreur d'Entra", async () => {
  const { statut, json } = await jetons((await choisir()).get("code"), { code_verifier: "x".repeat(64) });
  assert.equal(statut, 400);
  assert.deepEqual(json.error_codes, [50148]);
  assert.match(json.error_description, /^AADSTS50148: /);
  assert.ok(json.trace_id && json.correlation_id);
  assert.match(json.timestamp, /^\d{4}-\d\d-\d\d \d\d:\d\d:\d\dZ$/);
});

test("une redirection non inscrite ou une application inconnue n'est jamais suivie", async () => {
  const redirection = await appeler("GET", `/oauth2/v2.0/authorize?${demande({ redirect_uri: "https://pirate.exemple/" })}`);
  const application = await appeler("GET", `/oauth2/v2.0/authorize?${demande({ client_id: "inconnue" })}`);
  const choix = await appeler("POST", "/oauth2/v2.0/authorize", demande({ redirect_uri: "https://pirate.exemple/", compte: A.comptes[0].oid }));
  assert.deepEqual([redirection.json.error_codes[0], application.json.error_codes[0], choix.json.error_codes[0]], [50011, 700016, 50011]);
  assert.equal(redirection.vers ?? application.vers ?? choix.vers, undefined);
});

test("PKCE S256 est exigé et prompt=none sans session renvoie login_required", async () => {
  const absent = retour(await appeler("GET", `/oauth2/v2.0/authorize?${demande({ code_challenge: "" })}`));
  const simple = retour(await appeler("GET", `/oauth2/v2.0/authorize?${demande({ code_challenge_method: "plain" })}`));
  const silencieux = retour(await appeler("GET", `/oauth2/v2.0/authorize?${demande({ prompt: "none" })}`));
  assert.match(absent.get("error_description"), /AADSTS50147/);
  assert.match(simple.get("error_description"), /AADSTS50149/);
  assert.equal(silencieux.get("error"), "login_required");
  assert.equal(silencieux.get("state"), "etat");
});

test("un compte non affecté ou d'un autre répertoire est refusé", async () => {
  assert.match((await choisir(A.comptes[2])).get("error_description"), /AADSTS50105/);
  assert.match((await choisir(B.comptes[0])).get("error_description"), /AADSTS50034/);
});

test("au-delà de 200 groupes, la revendication est remplacée par sa source", async () => {
  const grand = contenu((await jetons((await choisir(A.comptes[3])).get("code"))).json.id_token);
  const petit = contenu((await jetons((await choisir()).get("code"))).json.id_token);
  assert.equal(grand.groups, undefined);
  assert.deepEqual(grand._claim_names, { groups: "src1" });
  assert.equal(petit.groups.length, 2);
});

test("le renouvellement tourne et s'arrête 24 h après la connexion", async () => {
  const premier = (await jetons((await choisir()).get("code"))).json.refresh_token;
  instant += 23 * 3600_000;
  const second = (await jetons("", { grant_type: "refresh_token", refresh_token: premier })).json.refresh_token;
  assert.ok(second);
  assert.equal((await jetons("", { grant_type: "refresh_token", refresh_token: premier })).json.error, "invalid_grant");
  instant += 2 * 3600_000;
  assert.equal((await jetons("", { grant_type: "refresh_token", refresh_token: second })).json.error, "invalid_grant");
});

test("un code d'un répertoire n'est pas échangeable dans l'autre ; un répertoire inconnu est refusé", async () => {
  const code = (await choisir()).get("code");
  const ailleurs = await appeler("POST", "/oauth2/v2.0/token", new URLSearchParams({ client_id: B.applications[0].clientId, grant_type: "authorization_code", code,
    redirect_uri: CLIENT.redirections[0], code_verifier: VERIFICATEUR }), B.tid);
  const inconnu = await appeler("GET", "/v2.0/.well-known/openid-configuration", undefined, "inconnu");
  assert.equal(ailleurs.json.error, "invalid_grant");
  assert.equal(inconnu.json.error_codes[0], 90002);
});

test("CORS du jeton : seule l'origine d'une redirection inscrite est admise", async () => {
  const admise = await appeler("OPTIONS", "/oauth2/v2.0/token");
  const refusee = await entra.traiter({ methode: "OPTIONS", url: new URL(`http://localhost:8126/${A.tid}/oauth2/v2.0/token`), corps: new URLSearchParams(), origine: "https://pirate.exemple" });
  assert.equal(admise.cors, ORIGINE);
  assert.equal(refusee.cors, undefined);
});

test("les commandes d'essai : rotation, panne des clés, revendication altérée ou absente", async () => {
  const { jeton } = (await essai("jeton", { tid: A.tid, revendications: JSON.stringify({ aud: "autre", exp: null }) })).json;
  assert.equal(contenu(jeton).aud, "autre");
  assert.equal(contenu(jeton).exp, undefined);
  assert.equal(await signatureValide(jeton), true);
  await essai("rotation", { tid: A.tid });
  assert.equal(await signatureValide(jeton), false);
  await essai("cles", { panne: "true" });
  assert.equal((await appeler("GET", "/discovery/v2.0/keys")).statut, 503);
});

test("la page de choix échappe les paramètres reçus", async () => {
  const { html } = await appeler("GET", `/oauth2/v2.0/authorize?${demande({ state: "\"><script>alert(1)</script>" })}`);
  assert.doesNotMatch(html, /<script>/);
});

test("la déconnexion ne redirige que vers une adresse inscrite", async () => {
  const inscrite = await appeler("GET", `/oauth2/v2.0/logout?post_logout_redirect_uri=${encodeURIComponent(CLIENT.redirections[0])}`);
  const pirate = await appeler("GET", "/oauth2/v2.0/logout?post_logout_redirect_uri=https%3A%2F%2Fpirate.exemple");
  assert.equal(inscrite.vers, CLIENT.redirections[0]);
  assert.equal(pirate.vers, undefined);
});
