import { createHash, randomBytes, randomInt, randomUUID } from "node:crypto";
import { acces, communes, graph, identite, sujet, Trousseau } from "./jetons.js";

const DUREE_CODE = 60_000;
const DUREE_RENOUVELLEMENT_SPA = 24 * 3600_000;
const echapper = (texte) => String(texte).replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);

/** Simulateur local d'Entra ID (points d'accès v2.0). Horloge injectée ; codes et jetons de renouvellement en mémoire. */
export class EntraSimule {
  constructor(donnees, horloge = Date.now) {
    this.repertoires = donnees.repertoires;
    this.horloge = horloge;
    this.trousseaux = new Map(this.repertoires.map(({ tid }) => [tid, new Trousseau()]));
    this.codes = new Map();
    this.renouvellements = new Map();
    this.clesEnPanne = false;
  }

  async traiter({ methode, url, corps, origine }) {
    if (url.pathname === "/sante") return { statut: 200, json: { statut: "UP" } };
    if (url.pathname.startsWith("/_essai/")) return this.essai(methode, url, corps);
    const [, tid, ...reste] = url.pathname.split("/");
    const repertoire = this.repertoires.find((candidat) => candidat.tid === tid);
    if (repertoire === undefined) return this.erreur(400, "invalid_request", 90002, `Tenant '${tid}' not found.`);
    const contexte = { repertoire, base: `${url.origin}/${tid}`, emetteur: `${url.origin}/${tid}/v2.0`, origine };
    const route = `${methode} /${reste.join("/")}`;
    if (route === "GET /v2.0/.well-known/openid-configuration") return { statut: 200, json: this.decouverte(contexte), cors: "*" };
    if (route === "GET /discovery/v2.0/keys") {
      return this.clesEnPanne ? { statut: 503, json: {} } : { statut: 200, json: this.trousseaux.get(tid).publiques(contexte.emetteur), cors: "*" };
    }
    if (route === "GET /oauth2/v2.0/authorize") return this.autoriser(contexte, url.searchParams);
    if (route === "POST /oauth2/v2.0/authorize") return this.choisir(contexte, corps);
    if (route === "POST /oauth2/v2.0/token") return this.echanger(contexte, corps);
    if (route === "OPTIONS /oauth2/v2.0/token") return this.prevol(contexte);
    if (route === "GET /oauth2/v2.0/logout") return this.deconnecter(contexte, url.searchParams);
    return { statut: 404, json: {} };
  }

  decouverte({ base, emetteur }) {
    return { issuer: emetteur, authorization_endpoint: `${base}/oauth2/v2.0/authorize`, token_endpoint: `${base}/oauth2/v2.0/token`,
      jwks_uri: `${base}/discovery/v2.0/keys`, end_session_endpoint: `${base}/oauth2/v2.0/logout`,
      token_endpoint_auth_methods_supported: ["client_secret_post", "private_key_jwt"], subject_types_supported: ["pairwise"],
      id_token_signing_alg_values_supported: ["RS256"], response_types_supported: ["code"], response_modes_supported: ["query", "fragment"],
      scopes_supported: ["openid", "profile", "email", "offline_access"] };
  }

  /** Refus avant redirection (application ou adresse inconnue) : jamais renvoyé à une adresse non inscrite. */
  refusAvantRedirection({ repertoire }, demande) {
    const client = repertoire.applications.find((app) => app.clientId === demande.get("client_id") && app.type === "spa");
    if (client === undefined) return { refus: this.erreur(400, "unauthorized_client", 700016, "Application not found in the directory.") };
    if (!client.redirections.includes(demande.get("redirect_uri"))) {
      return { refus: this.erreur(400, "invalid_request", 50011, "The reply address is missing, misconfigured, or doesn't match reply addresses configured for the app.") };
    }
    return { client };
  }

  autoriser(contexte, demande) {
    const { client, refus } = this.refusAvantRedirection(contexte, demande);
    if (refus !== undefined) return refus;
    if (demande.get("response_type") !== "code") return this.renvoyer(demande, { error: "unsupported_response_type", error_description: "Only code is supported." });
    if (!/^[A-Za-z0-9_-]{43,128}$/.test(demande.get("code_challenge") ?? "")) return this.renvoyerErreur(demande, "invalid_request", 50147, "Invalid size of Code_Challenge parameter.");
    if (demande.get("code_challenge_method") !== "S256") return this.renvoyerErreur(demande, "invalid_request", 50149, "Invalid Code_Challenge_method parameter.");
    if (demande.get("prompt") === "none") return this.renvoyerErreur(demande, "login_required", 50058, "Session information isn't sufficient for single-sign-on.");
    const champs = [...demande].map(([nom, valeur]) => `<input type="hidden" name="${echapper(nom)}" value="${echapper(valeur)}">`).join("");
    const boutons = contexte.repertoire.comptes.map((compte) => `<li><button name="compte" value="${compte.oid}">${echapper(compte.nom)} — ${echapper(compte.upn)}</button></li>`).join("");
    return { statut: 200, html: `<!doctype html><html lang="fr"><head><meta charset="utf-8"><title>Choisir un compte — bac à sable</title></head><body><main><h1>Choisir un compte</h1><p>Bac à sable local : ${echapper(contexte.repertoire.nom)}. Ce n'est pas un service de Microsoft.</p><form method="post" action="${contexte.base}/oauth2/v2.0/authorize">${champs}<ul>${boutons}</ul></form></main></body></html>` };
  }

  choisir(contexte, corps) {
    const { client, refus } = this.refusAvantRedirection(contexte, corps);
    if (refus !== undefined) return refus;
    const compte = contexte.repertoire.comptes.find(({ oid }) => oid === corps.get("compte"));
    if (compte === undefined) return this.renvoyerErreur(corps, "access_denied", 50034, "The user account does not exist in the directory.");
    if (client.affectationRequise && !compte.affecte) return this.renvoyerErreur(corps, "access_denied", 50105, "The signed in user isn't assigned to a role for the signed in app. Assign the user to the app.");
    const code = randomBytes(48).toString("base64url");
    this.codes.set(code, { tid: contexte.repertoire.tid, client, compte, defi: corps.get("code_challenge"), redirection: corps.get("redirect_uri"),
      etendues: (corps.get("scope") ?? "").split(" "), nonce: corps.get("nonce"), expire: this.horloge() + DUREE_CODE });
    return this.renvoyer(corps, { code, session_state: randomUUID() });
  }

  echanger(contexte, corps) {
    const client = contexte.repertoire.applications.find((app) => app.clientId === corps.get("client_id") && app.type === "spa");
    if (client === undefined) return this.erreur(400, "unauthorized_client", 700016, "Application not found in the directory.");
    const reponse = { authorization_code: () => this.parCode(contexte, client, corps), refresh_token: () => this.parRenouvellement(contexte, client, corps) }[corps.get("grant_type")];
    const rendue = reponse === undefined ? this.erreur(400, "unsupported_grant_type", 70003, "The grant type is not supported.") : reponse();
    return { ...rendue, cors: this.origineInscrite(client, contexte.origine) };
  }

  parCode(contexte, client, corps) {
    const code = this.codes.get(corps.get("code"));
    this.codes.delete(corps.get("code"));
    if (code === undefined || code.tid !== contexte.repertoire.tid || code.client !== client || code.redirection !== corps.get("redirect_uri") || code.expire < this.horloge()) {
      return this.erreur(400, "invalid_grant", 70008, "The authorization code is invalid, expired or already redeemed.");
    }
    if (createHash("sha256").update(corps.get("code_verifier") ?? "").digest("base64url") !== code.defi) {
      return this.erreur(400, "invalid_grant", 50148, "The code_verifier doesn't match the code_challenge supplied in the authorization request for PKCE.");
    }
    return this.emettre(contexte, code, this.horloge() + DUREE_RENOUVELLEMENT_SPA);
  }

  /** Application monopage : la durée de 24 h ne se prolonge pas au renouvellement. */
  parRenouvellement(contexte, client, corps) {
    const session = this.renouvellements.get(corps.get("refresh_token"));
    this.renouvellements.delete(corps.get("refresh_token"));
    if (session === undefined || session.client !== client || session.tid !== contexte.repertoire.tid || session.expireSession < this.horloge()) {
      return this.erreur(400, "invalid_grant", 700084, "The refresh token has expired or is invalid.");
    }
    return this.emettre(contexte, session, session.expireSession);
  }

  emettre(contexte, session, expireSession) {
    const trousseau = this.trousseaux.get(contexte.repertoire.tid);
    const api = contexte.repertoire.applications.find((app) => app.type === "api" && session.etendues.includes(`api://${app.clientId}/${app.etendue}`));
    const duree = randomInt(3600, 5401);
    const base = { ...contexte, compte: session.compte, maintenant: Math.floor(this.horloge() / 1000), duree };
    const json = { token_type: "Bearer", scope: session.etendues.join(" "), expires_in: duree, ext_expires_in: duree,
      access_token: api === undefined ? graph(trousseau, base) : trousseau.signer(acces(base, session.client, api)) };
    if (session.etendues.includes("openid")) json.id_token = trousseau.signer(identite(base, session.client, session.nonce));
    if (session.etendues.includes("offline_access")) {
      json.refresh_token = randomBytes(48).toString("base64url");
      this.renouvellements.set(json.refresh_token, { ...session, expireSession });
    }
    return { statut: 200, json };
  }

  prevol({ repertoire, origine }) {
    const inscrite = repertoire.applications.some((app) => app.type === "spa" && this.origineInscrite(app, origine) !== undefined);
    return { statut: 204, cors: inscrite ? origine : undefined };
  }

  origineInscrite(client, origine) { return client.redirections.some((adresse) => new URL(adresse).origin === origine) ? origine : undefined; }

  deconnecter({ repertoire }, demande) {
    const retour = demande.get("post_logout_redirect_uri");
    const inscrit = repertoire.applications.some((app) => app.redirections?.some((adresse) => adresse === retour));
    return inscrit ? { statut: 302, vers: retour } : { statut: 200, html: "<!doctype html><html lang=\"fr\"><title>Déconnexion</title><main><h1>Vous êtes déconnecté</h1></main></html>" };
  }

  /** Commandes d'essai, absentes du vrai service : panne des clés, rotation, jeton à revendications altérées. */
  essai(methode, url, corps) {
    if (methode !== "POST") return { statut: 405, json: {} };
    if (url.pathname === "/_essai/cles") { this.clesEnPanne = corps.get("panne") === "true"; return { statut: 204 }; }
    const repertoire = this.repertoires.find(({ tid }) => tid === corps.get("tid"));
    if (repertoire === undefined) return { statut: 404, json: {} };
    const trousseau = this.trousseaux.get(repertoire.tid);
    if (url.pathname === "/_essai/rotation") { trousseau.tourner(); return { statut: 204 }; }
    if (url.pathname !== "/_essai/jeton") return { statut: 404, json: {} };
    const compte = repertoire.comptes.find(({ oid }) => oid === corps.get("oid")) ?? repertoire.comptes[0];
    const api = repertoire.applications.find(({ type }) => type === "api");
    const contexte = { repertoire, compte, emetteur: `${url.origin}/${repertoire.tid}/v2.0`, maintenant: Math.floor(this.horloge() / 1000), duree: 3600 };
    const revendications = { ...communes(contexte), aud: api.clientId, sub: sujet(repertoire.tid, compte.oid, api.clientId), scp: api.etendue, ...JSON.parse(corps.get("revendications") ?? "{}") };
    return { statut: 200, json: { jeton: trousseau.signer(Object.fromEntries(Object.entries(revendications).filter(([, valeur]) => valeur !== null))) } };
  }

  erreur(statut, code, aadsts, description) {
    const trace = randomUUID();
    const correlation = randomUUID();
    const horodatage = new Date(this.horloge()).toISOString().replace("T", " ").replace(/\.\d+Z$/, "Z");
    return { statut, json: { error: code, error_description: `AADSTS${aadsts}: ${description} Trace ID: ${trace} Correlation ID: ${correlation} Timestamp: ${horodatage}`,
      error_codes: [aadsts], timestamp: horodatage, trace_id: trace, correlation_id: correlation } };
  }

  renvoyerErreur(demande, code, aadsts, description) { return this.renvoyer(demande, { error: code, error_description: `AADSTS${aadsts}: ${description}` }); }

  renvoyer(demande, parametres) {
    const retour = new URLSearchParams({ ...parametres, ...(demande.get("state") ? { state: demande.get("state") } : {}) });
    return { statut: 302, vers: `${demande.get("redirect_uri")}${demande.get("response_mode") === "fragment" ? "#" : "?"}${retour}` };
  }
}
