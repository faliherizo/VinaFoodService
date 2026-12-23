import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import type { APIRequestContext } from "./session";

const OUTIL_JETON = fileURLToPath(new URL("../../backend/outils/jeton-dev.sh", import.meta.url));

/** API visée : celle que lance Playwright (8122) ou celle de la pile conteneurisée (`VINAFOOD_E2E_API`, docker-compose.yml). */
export const ADRESSE_API = process.env["VINAFOOD_E2E_API"] ?? "http://localhost:8122";

/** Jeton de développement (profil local) du tenant de démonstration, avec toutes les permissions du squelette. */
export function jeton(tenant: string): string {
  return execFileSync(OUTIL_JETON, [tenant], { encoding: "utf-8" }).trim();
}

let sequence = 0;

/** Valeur unique au tir : chaque « # » du gabarit reçoit un chiffre dérivé de l'horloge, du processus et d'un compteur. */
export function valeurUnique(gabarit: string): string {
  sequence += 1;
  const chiffres = `${String(Date.now())}${String(process.pid)}${String(sequence)}`.split("").reverse().join("");
  let rang = 0;
  return gabarit.replace(/#/g, () => chiffres[rang++ % chiffres.length] ?? "0");
}

/** Nom unique au tir (lettres seulement, pour rester recherchable par préfixe). */
export function nomUnique(gabarit: string): string {
  return `${gabarit}${valeurUnique("######").replace(/\d/g, (chiffre) => String.fromCharCode(97 + Number(chiffre)))}`;
}

/** Crée un site par l'API (Arrange), au fuseau par défaut de la plateforme, et renvoie son identifiant. */
export async function creerInstallation(api: APIRequestContext, tenant: string, code: string, nom: string): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/installations`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { code, nom, activeDu: "2020-01-01" },
  });
  if (reponse.status() !== 201) throw new Error(`Installation refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

/**
 * Renomme un site par l'API, comme une autre session (VF-01d) : version lue en ETag, renvoyée en If-Match (ADR 0040) ; le
 * fuseau de la plateforme est conservé, la région et la capacité sont retirées. L'auteur est le sujet du jeton de développement.
 */
export async function renommerInstallationParAutreSession(api: APIRequestContext, tenant: string, installation: string,
  nom: string): Promise<void> {
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  const lecture = await api.get(`${ADRESSE_API}/api/v1/installations/${installation}`, { headers: autorisation });
  const version = lecture.headers()["etag"];
  if (lecture.status() !== 200 || version === undefined) throw new Error(`Lecture refusée : ${String(lecture.status())}`);
  const { fuseau } = (await lecture.json()) as { fuseau: string };
  const reponse = await api.put(`${ADRESSE_API}/api/v1/installations/${installation}`, {
    headers: { ...autorisation, "If-Match": version }, data: { nom, fuseau } });
  if (reponse.status() !== 204) throw new Error(`Modification refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

const CATALOGUES = "/api/v1/referentiels/catalogues";

/**
 * Site fixe du tenant de démonstration, avec ses lieux de stockage (créés au premier tir, réutilisés ensuite) :
 * les scénarios ne multiplient pas les sites, référentiel borné à 200 par tenant.
 */
export async function installationFixe(api: APIRequestContext, tenant: string,
  fixe: { readonly code: string; readonly nom: string; readonly lieux: readonly { readonly code: string; readonly nom: string }[] }):
  Promise<string> {
  const id = await creerOuRetrouver(api, tenant, { creation: "/api/v1/installations", liste: "/api/v1/installations" },
    { code: fixe.code, nom: fixe.nom, activeDu: "2020-01-01" });
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  for (const lieu of fixe.lieux) {
    const reponse = await api.post(`${ADRESSE_API}/api/v1/installations/${id}/lieux-stockage`, { headers: autorisation, data: lieu });
    if (![201, 409].includes(reponse.status())) throw new Error(`Lieu de stockage refusé : ${String(reponse.status())}`);
  }
  return id;
}

async function creer(api: APIRequestContext, tenant: string, chemin: string, corps: Readonly<Record<string, unknown>>): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}${chemin}`, { headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: corps });
  if (reponse.status() !== 201) throw new Error(`Création refusée (${chemin}) : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

/** Crée un catalogue par l'API (Arrange) et renvoie son identifiant. */
export function creerCatalogue(api: APIRequestContext, tenant: string, code: string, libelle: string): Promise<string> {
  return creer(api, tenant, CATALOGUES, { code, libelles: { "fr-CA": libelle } });
}

/**
 * Modifie les libellés d'un catalogue par l'API, comme une autre session (EF-003) : version lue en ETag, renvoyée en If-Match
 * (ADR 0040). L'auteur est le sujet du jeton de développement.
 */
export async function modifierCatalogueParAutreSession(api: APIRequestContext, tenant: string, catalogue: string,
  libelle: string): Promise<void> {
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  const lecture = await api.get(`${ADRESSE_API}${CATALOGUES}/${catalogue}`, { headers: autorisation });
  const version = lecture.headers()["etag"];
  if (lecture.status() !== 200 || version === undefined) throw new Error(`Lecture refusée : ${String(lecture.status())}`);
  const reponse = await api.put(`${ADRESSE_API}${CATALOGUES}/${catalogue}`, { headers: { ...autorisation, "If-Match": version },
    data: { libelles: { "fr-CA": libelle } } });
  if (reponse.status() !== 204) throw new Error(`Modification refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Catalogue visé par une préparation : contexte de requête, tenant et identifiant du catalogue. */
export interface CatalogueCible { readonly api: APIRequestContext; readonly tenant: string; readonly catalogue: string }

/** Ajoute une valeur en vigueur depuis 2020 (Arrange) et renvoie son identifiant. */
export function creerValeur(cible: CatalogueCible, code: string, libelle: string): Promise<string> {
  return creer(cible.api, cible.tenant, `${CATALOGUES}/${cible.catalogue}/valeurs`,
    { code, libelles: { "fr-CA": libelle }, effetDu: "2020-01-01" });
}

/** Crée une correspondance en vigueur depuis 2020 (Arrange) et renvoie son identifiant. */
export function creerCorrespondance(cible: CatalogueCible, origine: { readonly systemeSource: string; readonly codeSource: string },
  valeurId: string): Promise<string> {
  return creer(cible.api, cible.tenant, `${CATALOGUES}/${cible.catalogue}/correspondances`, { ...origine, valeurId, effetDu: "2020-01-01" });
}

/** Jeton d'un utilisateur précis du tenant : ses droits sont ceux des rôles qui lui sont attribués (MT-07). */
export function jetonSujet(tenant: string, sujet: string): string {
  return execFileSync(OUTIL_JETON, [tenant], { encoding: "utf-8", env: { ...process.env, SUJET: sujet } }).trim();
}

/** Jeton d'un opérateur de plateforme nommé, avec ses permissions : deux opérateurs distincts pour la double validation (MT-09 b). */
export function jetonOperateur(sujet: string, permissions: readonly string[]): string {
  return execFileSync(OUTIL_JETON, ["--plateforme", permissions.join(",")], { encoding: "utf-8", env: { ...process.env, SUJET: sujet } }).trim();
}

/** Jeton d'opérateur de la console plateforme (ADR 0011) : portée « plateforme », sans tenant. */
export function jetonPlateforme(): string {
  return execFileSync(OUTIL_JETON, ["--plateforme"], { encoding: "utf-8" }).trim();
}

/** Crée une région par l'API (Arrange) et renvoie son identifiant. */
export function creerRegion(api: APIRequestContext, tenant: string, code: string, nom: string): Promise<string> {
  return creer(api, tenant, "/api/v1/regions", { code, nom });
}

/** Inscrit une organisation partenaire par l'API (Arrange) et renvoie son identifiant. */
export function creerPartenaire(api: APIRequestContext, tenant: string,
  partenaire: { readonly code: string; readonly nom: string; readonly nature: "PRESTATAIRE" | "FOURNISSEUR" }): Promise<string> {
  return creer(api, tenant, "/api/v1/organisations-partenaires", partenaire);
}

/**
 * Inscrit un utilisateur doté d'un rôle neuf sur tout le tenant et rattaché au donneur d'ordre (Arrange) et renvoie son identifiant :
 * sans rattachement explicite, il n'aurait aucun accès (ADR 0201).
 */
export async function inscrireAvecRole(api: APIRequestContext, tenant: string,
  inscription: { readonly sujet: string; readonly nomAffiche: string; readonly role: { readonly code: string; readonly nom: string;
    readonly permissions: readonly string[] } }): Promise<string> {
  const role = await creer(api, tenant, "/api/v1/acces/roles", inscription.role);
  const utilisateur = await creer(api, tenant, "/api/v1/acces/utilisateurs", { sujet: inscription.sujet, nomAffiche: inscription.nomAffiche });
  await creer(api, tenant, `/api/v1/acces/utilisateurs/${utilisateur}/attributions`, { roleId: role });
  await rattacher(api, tenant, utilisateur, { donneurOrdre: true });
  return utilisateur;
}

/** Rattache un utilisateur à une organisation partenaire par l'API (Arrange, VF-01c). */
export function rattacherOrganisation(api: APIRequestContext, tenant: string, utilisateur: string, partenaire: string): Promise<void> {
  return rattacher(api, tenant, utilisateur, { partenaireId: partenaire });
}

async function rattacher(api: APIRequestContext, tenant: string, utilisateur: string,
  cible: { readonly donneurOrdre: true } | { readonly partenaireId: string }): Promise<void> {
  const reponse = await api.put(`${ADRESSE_API}/api/v1/acces/utilisateurs/${utilisateur}/organisation`,
    { headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: cible });
  if (reponse.status() !== 204) throw new Error(`Rattachement refusé : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Affecte un prestataire à un site par l'API (Arrange). */
export async function affecterPartenaire(api: APIRequestContext, tenant: string, partenaire: string,
  affectation: { readonly installationId: string; readonly debut: string }): Promise<void> {
  await creer(api, tenant, `/api/v1/organisations-partenaires/${partenaire}/affectations`, affectation);
}

/** Ouvre un lieu de stockage dans un site par l'API (Arrange). */
export async function ouvrirLieuStockage(api: APIRequestContext, tenant: string, installation: string,
  lieu: { readonly code: string; readonly nom: string }): Promise<void> {
  await creer(api, tenant, `/api/v1/installations/${installation}/lieux-stockage`, lieu);
}

/** Crée, ou retrouve s'il existe (409), l'élément de ce code renvoyé par la liste (préparation partagée et idempotente). */
async function creerOuRetrouver(api: APIRequestContext, tenant: string, chemins: { readonly creation: string; readonly liste: string },
  corps: Readonly<Record<string, unknown>>): Promise<string> {
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  const reponse = await api.post(`${ADRESSE_API}${chemins.creation}`, { headers: autorisation, data: corps });
  if (reponse.status() === 201) return ((await reponse.json()) as { id: string }).id;
  if (reponse.status() !== 409) throw new Error(`Création refusée (${chemins.creation}) : ${String(reponse.status())}`);
  const liste = (await (await api.get(`${ADRESSE_API}${chemins.liste}`, { headers: autorisation })).json()) as
    { id: string; code: string }[] | { elements: { id: string; code: string }[] };
  const elements = Array.isArray(liste) ? liste : liste.elements;
  const trouve = elements.find((element) => element.code === corps["code"]);
  if (trouve === undefined) throw new Error(`Élément ${String(corps["code"])} introuvable après un 409`);
  return trouve.id;
}

/** Catalogue fixe du tenant (créé au premier tir, réutilisé ensuite). */
export function catalogueFixe(api: APIRequestContext, tenant: string, code: string, libelle: string): Promise<string> {
  return creerOuRetrouver(api, tenant, { creation: CATALOGUES, liste: CATALOGUES }, { code, libelles: { "fr-CA": libelle } });
}

/** Valeur fixe d'un catalogue, en vigueur depuis 2020 (créée au premier tir, réutilisée ensuite). */
export function valeurDuCatalogue(cible: CatalogueCible, valeur: { readonly code: string; readonly libelle: string }): Promise<string> {
  const chemin = `${CATALOGUES}/${cible.catalogue}/valeurs`;
  return creerOuRetrouver(cible.api, cible.tenant, { creation: chemin, liste: `${chemin}?taille=100` },
    { code: valeur.code, libelles: { "fr-CA": valeur.libelle }, effetDu: "2020-01-01" });
}

/** Valeur fixe d'un catalogue et sa correspondance depuis le système source (créées au premier tir, réutilisées ensuite). */
export async function valeurFixe(cible: CatalogueCible, valeur: { readonly code: string; readonly libelle: string;
  readonly codeSource: string }, systemeSource: string): Promise<string> {
  const id = await valeurDuCatalogue(cible, valeur);
  const reponse = await cible.api.post(`${ADRESSE_API}${CATALOGUES}/${cible.catalogue}/correspondances`, {
    headers: { Authorization: `Bearer ${jeton(cible.tenant)}` },
    data: { systemeSource, codeSource: valeur.codeSource, valeurId: id, effetDu: "2020-01-01" },
  });
  if (![201, 409].includes(reponse.status())) throw new Error(`Correspondance refusée : ${String(reponse.status())}`);
  return id;
}

/** Crée une recette (brouillon) au premier type de plat en vigueur du tenant ; rend son identifiant (VF-04b). */
export async function creerRecette(api: APIRequestContext, tenant: string, nom: string, portionsBase: number): Promise<string> {
  const entetes = { Authorization: `Bearer ${jeton(tenant)}` };
  const references = await api.get(`${ADRESSE_API}/api/v1/recette/references`, { headers: entetes });
  const typesPlat = ((await references.json()) as { typesPlat: readonly { id: string; estEnVigueur: boolean }[] }).typesPlat;
  const typePlat = typesPlat.find((type) => type.estEnVigueur);
  if (typePlat === undefined) throw new Error("Aucun type de plat en vigueur dans le tenant de démonstration.");
  const reponse = await api.post(`${ADRESSE_API}/api/v1/recette/recettes`, { headers: entetes,
    data: { nom, typePlatId: typePlat.id, portionsBase } });
  if (!reponse.ok()) throw new Error(`Recette non créée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

/** Dépose une photographie par l'API (Arrange) : le binaire tel quel, son type et son texte de remplacement. */
export async function ajouterPhoto(api: APIRequestContext, tenant: string, recette: string,
                                   photo: { readonly octets: Buffer; readonly typeMedia: string; readonly texte: string }): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/recette/recettes/${recette}/photos?texteRemplacement=${encodeURIComponent(photo.texte)}`,
    { headers: { Authorization: `Bearer ${jeton(tenant)}`, "Content-Type": photo.typeMedia }, data: photo.octets });
  if (!reponse.ok()) throw new Error(`Photo non ajoutée : ${String(reponse.status())} ${await reponse.text()}`);
}
