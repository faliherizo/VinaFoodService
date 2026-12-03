import { createHash, createPublicKey, generateKeyPairSync, randomBytes, sign } from "node:crypto";

const b64 = (valeur) => Buffer.from(valeur).toString("base64url");
const SEUIL_GROUPES = 200;

/** Deux clés RS256 publiées, dont une signe ; la rotation retire la plus ancienne (il y a toujours plusieurs clés valides). */
export class Trousseau {
  constructor() { this.cles = [this.nouvelle(), this.nouvelle()]; }
  nouvelle() {
    const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
    const jwk = createPublicKey(privateKey).export({ format: "jwk" });
    return { prive: privateKey, jwk: { ...jwk, use: "sig", kid: createHash("sha256").update(jwk.n).digest("base64url").slice(0, 27) } };
  }
  tourner() { this.cles = [this.cles[1], this.nouvelle()]; }
  publiques(emetteur) { return { keys: this.cles.map(({ jwk }) => ({ ...jwk, issuer: emetteur })) }; }
  signer(revendications, entete = {}) {
    const cle = this.cles[0];
    const corps = `${b64(JSON.stringify({ typ: "JWT", alg: "RS256", kid: cle.jwk.kid, ...entete }))}.${b64(JSON.stringify(revendications))}`;
    return `${corps}.${sign("RSA-SHA256", Buffer.from(corps), cle.prive).toString("base64url")}`;
  }
}

/** Sujet propre à l'application (« pairwise ») : la même personne a un sub différent pour chaque client, mais le même oid. */
export function sujet(tid, oid, clientId) { return createHash("sha256").update(`${tid}|${oid}|${clientId}`).digest("base64url"); }

function groupes(compte, base) {
  if (compte.groupes === 0) return {};
  if (compte.groupes > SEUIL_GROUPES) {
    return { _claim_names: { groups: "src1" }, _claim_sources: { src1: { endpoint: `${base}/users/${compte.oid}/getMemberObjects` } } };
  }
  return { groups: Array.from({ length: compte.groupes }, (_, rang) => `55555555-0000-4000-8000-${String(rang).padStart(12, "0")}`) };
}

export function communes({ emetteur, repertoire, compte, maintenant, duree }) {
  return { iss: emetteur, iat: maintenant, nbf: maintenant, exp: maintenant + duree, oid: compte.oid, tid: repertoire.tid,
    uti: randomBytes(16).toString("base64url"), ver: "2.0" };
}

export function identite(contexte, client, nonce) {
  return { ...communes({ ...contexte, duree: 3600 }), aud: client.clientId, sub: sujet(contexte.repertoire.tid, contexte.compte.oid, client.clientId),
    name: contexte.compte.nom, preferred_username: contexte.compte.upn, ...(nonce ? { nonce } : {}), ...groupes(contexte.compte, contexte.emetteur) };
}

/** Jeton d'accès v2 de NOTRE API : aud = identifiant client de l'API ; durée tirée entre 60 et 90 minutes. */
export function acces(contexte, client, api) {
  return { ...communes(contexte), aud: api.clientId, sub: sujet(contexte.repertoire.tid, contexte.compte.oid, api.clientId), azp: client.clientId,
    azpacr: "0", scp: api.etendue, name: contexte.compte.nom, preferred_username: contexte.compte.upn };
}

/** Sans étendue d'API, le jeton vise Microsoft Graph : son format est propriétaire, une API tierce ne peut pas le valider. */
export function graph(trousseau, contexte) {
  const jeton = trousseau.signer({ ...communes(contexte), aud: "00000003-0000-0000-c000-000000000000", scp: "openid profile" }, { nonce: randomBytes(12).toString("base64url") });
  return `${jeton.slice(0, -8)}AAAAAAAA`;
}
