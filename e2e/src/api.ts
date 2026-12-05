import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import type { APIRequestContext } from "./session";
import type { PatientGabarit } from "./donnees";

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

export interface PatientCree { readonly id: string; readonly nom: string; readonly valeurs: readonly string[] }

/** Prépare un patient par l'API (Arrange) ; l'interface est testée, pas réutilisée pour préparer. */
export async function creerPatient(api: APIRequestContext, tenant: string, gabarit: PatientGabarit): Promise<PatientCree> {
  const nom = nomUnique(gabarit.gabaritNom);
  const valeurs = gabarit.identifiants.map((identifiant) => valeurUnique(identifiant.gabaritValeur));
  const reponse = await api.post(`${ADRESSE_API}/api/v1/patients`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: {
      nom, prenom: gabarit.prenom, dateNaissance: gabarit.dateNaissance,
      identifiants: gabarit.identifiants.map((identifiant, rang) => ({
        codeType: identifiant.codeType, installationId: identifiant.installationId, valeur: valeurs[rang],
      })),
    },
  });
  if (reponse.status() !== 201) throw new Error(`Création du patient refusée : ${String(reponse.status())} ${await reponse.text()}`);
  const corps = (await reponse.json()) as { id: string };
  return { id: corps.id, nom, valeurs };
}

/** Forme normalisée d'une valeur, comme le référentiel la conserve (sans espaces, points ni tirets ; majuscules). */
export function normaliser(valeur: string): string {
  return valeur.replace(/[\s.-]/g, "").toUpperCase();
}

/** Affichage masqué attendu : jamais plus de la moitié de la valeur visible (ValeurMasquee côté serveur). */
export function masque(valeur: string, visibles: number): string {
  const normalisee = normaliser(valeur);
  const montres = Math.min(visibles, Math.floor(normalisee.length / 2));
  return "•".repeat(normalisee.length - montres) + normalisee.slice(normalisee.length - montres);
}

/** Configure un type d'identifiant dans un tenant (Arrange) ; déjà présent (409) = déjà configuré. */
export async function configurerType(api: APIRequestContext, tenant: string, type: Readonly<Record<string, unknown>>): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/referentiels/types-identifiant`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: type,
  });
  if (![201, 409].includes(reponse.status())) throw new Error(`Type refusé : ${String(reponse.status())} ${await reponse.text()}`);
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
 * Site fixe du tenant de démonstration, avec ses lieux de stockage et son connecteur (créés au premier tir, réutilisés ensuite) :
 * les scénarios ne multiplient pas les sites, référentiel borné à 200 par tenant.
 */
export async function installationFixe(api: APIRequestContext, tenant: string,
  fixe: { readonly code: string; readonly nom: string; readonly lieux: readonly { readonly code: string; readonly nom: string }[];
    readonly connecteur?: Omit<ConnecteurDemande, "installationId"> }): Promise<string> {
  const id = await creerOuRetrouver(api, tenant, { creation: "/api/v1/installations", liste: "/api/v1/installations" },
    { code: fixe.code, nom: fixe.nom, activeDu: "2020-01-01" });
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  for (const lieu of fixe.lieux) {
    const reponse = await api.post(`${ADRESSE_API}/api/v1/installations/${id}/lieux-stockage`, { headers: autorisation, data: lieu });
    if (![201, 409].includes(reponse.status())) throw new Error(`Lieu de stockage refusé : ${String(reponse.status())}`);
  }
  if (fixe.connecteur !== undefined) {
    const reponse = await api.post(`${ADRESSE_API}/api/v1/integration/connecteurs`, { headers: autorisation,
      data: { ...fixe.connecteur, installationId: id } });
    if (![201, 409].includes(reponse.status())) throw new Error(`Connecteur refusé : ${String(reponse.status())}`);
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

/** Inscrit un utilisateur doté d'un rôle neuf sur tout le tenant (Arrange) et renvoie son identifiant. */
export async function inscrireAvecRole(api: APIRequestContext, tenant: string,
  inscription: { readonly sujet: string; readonly nomAffiche: string; readonly role: { readonly code: string; readonly nom: string;
    readonly permissions: readonly string[] } }): Promise<string> {
  const role = await creer(api, tenant, "/api/v1/acces/roles", inscription.role);
  const utilisateur = await creer(api, tenant, "/api/v1/acces/utilisateurs", { sujet: inscription.sujet, nomAffiche: inscription.nomAffiche });
  await creer(api, tenant, `/api/v1/acces/utilisateurs/${utilisateur}/attributions`, { roleId: role });
  return utilisateur;
}

/** Rattache un utilisateur à une organisation partenaire par l'API (Arrange, VF-01c). */
export async function rattacherOrganisation(api: APIRequestContext, tenant: string, utilisateur: string, partenaire: string): Promise<void> {
  const reponse = await api.put(`${ADRESSE_API}/api/v1/acces/utilisateurs/${utilisateur}/organisation`,
    { headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { partenaireId: partenaire } });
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

/** Dépose un message HL7 v2 au connecteur, comme le moteur d'interface du tenant (ST-01). */
export function envoyerHl7(api: APIRequestContext, tenant: string, connecteur: string, message: string) {
  return api.post(`${ADRESSE_API}/api/v1/integration/connecteurs/${encodeURIComponent(connecteur)}/messages`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}`, "Content-Type": "text/plain" }, data: message,
  });
}

/** Identifiant du patient portant ce numéro de dossier (recherche par empreinte), s'il existe. */
export async function patientDuDossier(api: APIRequestContext, tenant: string, dossier: string): Promise<string | undefined> {
  const recherche = await api.post(`${ADRESSE_API}/api/v1/patients/recherches`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { identifiant: { codeType: "DOSSIER", valeur: dossier } },
  });
  return ((await recherche.json()) as { elements: { id: string }[] }).elements[0]?.id;
}

/** Séjours du patient portant ce numéro de dossier. */
export async function sejoursDuDossier(api: APIRequestContext, tenant: string, dossier: string): Promise<unknown[]> {
  const patient = await patientDuDossier(api, tenant, dossier);
  if (patient === undefined) return [];
  return (await (await api.get(`${ADRESSE_API}/api/v1/patients/${patient}/sejours`,
    { headers: { Authorization: `Bearer ${jeton(tenant)}` } })).json()) as unknown[];
}

/** Résultats de laboratoire du patient portant ce numéro de dossier (ST-01 bis), chacun avec ses versions. */
export async function resultatsDuDossier(api: APIRequestContext, tenant: string, dossier: string): Promise<unknown[]> {
  const patient = await patientDuDossier(api, tenant, dossier);
  if (patient === undefined) return [];
  const reponse = await api.get(`${ADRESSE_API}/api/v1/patients/${patient}/resultats`,
    { headers: { Authorization: `Bearer ${jeton(tenant)}` } });
  return ((await reponse.json()) as { elements: unknown[] }).elements;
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

/** Désigne le catalogue du tenant pour un rôle de module (ex. `microbiologie.antibiotiques`, VM-05) ; redésigner le même est sans effet. */
export async function designerCatalogue(api: APIRequestContext, tenant: string, role: string, catalogueId: string): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/referentiels/designations`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { role, catalogueId },
  });
  if (reponse.status() !== 204) throw new Error(`Désignation refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Paramètres courants du laboratoire du tenant : un essai qui ne change qu'un catalogue garde le reste (codes d'observation). */
export async function lireParametresLaboratoire(api: APIRequestContext, tenant: string): Promise<Readonly<Record<string, unknown>>> {
  const reponse = await api.get(`${ADRESSE_API}/api/v1/laboratoire/parametres`, { headers: { Authorization: `Bearer ${jeton(tenant)}` } });
  if (reponse.status() !== 200) throw new Error(`Lecture refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return await reponse.json() as Readonly<Record<string, unknown>>;
}

/** Désigne les catalogues et les codes d'observation du laboratoire du tenant (ST-01 bis). */
export async function designerLaboratoire(api: APIRequestContext, tenant: string, designation: Readonly<Record<string, unknown>>):
Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/laboratoire/parametres`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: designation,
  });
  if (reponse.status() !== 204) throw new Error(`Désignation refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

export interface ConnecteurDemande {
  readonly code: string; readonly nom: string; readonly systemeSource: string; readonly installationId: string;
  readonly typeDossier: string; readonly typeProvincial?: string;
}

/** Crée un connecteur par l'API (Arrange). */
export async function creerConnecteur(api: APIRequestContext, tenant: string, demande: ConnecteurDemande): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/integration/connecteurs`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: demande,
  });
  if (reponse.status() !== 201) throw new Error(`Connecteur refusé : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Crée un patient portant ce NAM (Arrange) et renvoie son identifiant. */
export async function creerPatientAuNam(api: APIRequestContext, tenant: string,
  patient: { readonly nom: string; readonly prenom: string; readonly dateNaissance: string; readonly nam: string }): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/patients`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: { nom: patient.nom, prenom: patient.prenom, dateNaissance: patient.dateNaissance,
      identifiants: [{ codeType: "NAM", valeur: patient.nam }] },
  });
  if (reponse.status() !== 201) throw new Error(`Création du patient refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";

/** Antimicrobien relu par l'API : historique des DDD (vérification d'un ajout). */
export interface AntimicrobienLu { readonly historiqueDdd: readonly { readonly voie: string; readonly effetDu: string }[] }

/** Relit un antimicrobien par l'API (Assert, VM-01). */
export async function lireAntimicrobien(api: APIRequestContext, tenant: string, id: string): Promise<AntimicrobienLu> {
  const reponse = await api.get(`${ADRESSE_API}${ANTIMICROBIENS}/${id}`, { headers: { Authorization: `Bearer ${jeton(tenant)}` } });
  if (reponse.status() !== 200) throw new Error(`Lecture de l'antimicrobien refusée : ${String(reponse.status())}`);
  return (await reponse.json()) as AntimicrobienLu;
}

/**
 * Modifie l'abréviation d'un antimicrobien par l'API, comme une autre session (VM-01, CA-5) : version lue en ETag, renvoyée en
 * If-Match (ADR 0040). L'auteur est le sujet du jeton de développement.
 */
export async function modifierAntimicrobienParAutreSession(api: APIRequestContext, tenant: string, id: string,
  antimicrobien: { readonly libelle: string; readonly abreviation: string; readonly codeAtc: string }): Promise<void> {
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  const lecture = await api.get(`${ADRESSE_API}${ANTIMICROBIENS}/${id}`, { headers: autorisation });
  const version = lecture.headers()["etag"];
  if (lecture.status() !== 200 || version === undefined) throw new Error(`Lecture refusée : ${String(lecture.status())}`);
  const reponse = await api.put(`${ADRESSE_API}${ANTIMICROBIENS}/${id}`, { headers: { ...autorisation, "If-Match": version },
    data: { libelles: { "fr-CA": antimicrobien.libelle }, abreviation: antimicrobien.abreviation, codeAtc: antimicrobien.codeAtc } });
  if (reponse.status() !== 204) throw new Error(`Modification refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Prépare un antimicrobien par l'API (Arrange, VM-01) ; rend son identifiant. */
export async function creerAntimicrobien(api: APIRequestContext, tenant: string,
  antimicrobien: { readonly code: string; readonly libelle: string; readonly abreviation: string; readonly codeAtc: string }): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}${ANTIMICROBIENS}`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: { code: antimicrobien.code, libelles: { "fr-CA": antimicrobien.libelle }, abreviation: antimicrobien.abreviation,
      codeAtc: antimicrobien.codeAtc },
  });
  if (!reponse.ok()) throw new Error(`Création de l'antimicrobien refusée : ${String(reponse.status())}`);
  return ((await reponse.json()) as { id: string }).id;
}

/** Définit une DDD datée par l'API (Arrange, VM-01-R) : voie et unité en codes des catalogues désignés. */
export async function definirDdd(api: APIRequestContext, tenant: string, id: string,
  ddd: { readonly voie: string; readonly quantite: number; readonly unite: string; readonly effetDu: string }): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}${ANTIMICROBIENS}/${id}/ddd`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: ddd,
  });
  if (reponse.status() !== 204) throw new Error(`DDD refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Place l'antimicrobien sous surveillance à partir d'aujourd'hui (Arrange, VM-10 : seule une molécule surveillée est dépistée). */
export async function placerSousSurveillance(api: APIRequestContext, tenant: string, id: string, aujourdhui: string): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}${ANTIMICROBIENS}/${id}/surveillance`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { effetDu: aujourdhui },
  });
  if (reponse.status() !== 204) throw new Error(`Mise sous surveillance refusée : ${String(reponse.status())}`);
}

const REGLES = "/api/v1/decision/regles";

/** Règle de dépistage et son premier brouillon, rédigés par l'administratrice de démonstration (Arrange, VM-10) ; rend son identifiant. */
export async function creerRegleDepistage(api: APIRequestContext, tenant: string, regle: Readonly<Record<string, unknown>>): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}${REGLES}`, { headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: regle });
  if (reponse.status() !== 201) throw new Error(`Création de la règle refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

/** Approuve le premier brouillon par une autre personne que sa rédactrice (quatre yeux, VM-10), sur la version lue. */
export async function approuverPremiereVersion(api: APIRequestContext, tenant: string, approbateur: string, regle: string): Promise<void> {
  const autorisation = { Authorization: `Bearer ${jetonSujet(tenant, approbateur)}` };
  const lecture = await api.get(`${ADRESSE_API}${REGLES}/${regle}`, { headers: autorisation });
  const version = lecture.headers()["etag"];
  if (lecture.status() !== 200 || version === undefined) throw new Error(`Lecture de la règle refusée : ${String(lecture.status())}`);
  const reponse = await api.post(`${ADRESSE_API}${REGLES}/${regle}/versions/1/approbation`, { headers: { ...autorisation, "If-Match": version } });
  if (reponse.status() !== 204) throw new Error(`Approbation refusée : ${String(reponse.status())} ${await reponse.text()}`);
}

/** Cas chirurgical saisi par l'administratrice de démonstration (Arrange, VM-11) : heures locales AAAA-MM-JJTHH:MM ; rend son identifiant. */
export async function saisirChirurgie(api: APIRequestContext, tenant: string, cas: { readonly patientId: string;
  readonly typeChirurgie: string; readonly incisionLe: string; readonly finLe: string }): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/decision/chirurgies`, { headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: cas });
  if (reponse.status() !== 201) throw new Error(`Saisie de la chirurgie refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

interface DimensionsConsommationLues {
  readonly installations: readonly { readonly code: string; readonly unites: readonly { readonly id: string; readonly code?: string }[] }[];
}

/** Identifiant d'une unité, lu dans les valeurs proposées aux filtres de la consommation (VM-07) : l'URL de l'écran le porte. */
export async function uniteDeConsommation(api: APIRequestContext, tenant: string, lieu: { readonly installation: string;
  readonly unite: string }): Promise<string> {
  const reponse = await api.get(`${ADRESSE_API}/api/v1/consommation/dimensions`, { headers: { Authorization: `Bearer ${jeton(tenant)}` } });
  if (reponse.status() !== 200) throw new Error(`Lecture des dimensions refusée : ${String(reponse.status())} ${await reponse.text()}`);
  const dimensions = (await reponse.json()) as DimensionsConsommationLues;
  const unite = dimensions.installations.find((installation) => installation.code === lieu.installation)?.unites
    .find((candidate) => candidate.code === lieu.unite);
  if (unite === undefined) throw new Error(`Unité ${lieu.unite} absente des dimensions de la consommation`);
  return unite.id;
}

const LISTES_TRAVAIL = "/api/v1/listes-travail";

/** Crée une liste de travail personnelle propre au tir (VM-09) ; rend son identifiant. */
export async function creerListePersonnelle(api: APIRequestContext, tenant: string, nom: string): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}${LISTES_TRAVAIL}`, { headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: { nom, nature: "PERSONNELLE" } });
  if (reponse.status() !== 201) throw new Error(`Création de la liste refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}

/** Ajoute un usager à une liste de travail (VM-09), avec son annotation. */
export async function inscrireUsagerListe(api: APIRequestContext, tenant: string, liste: string,
  entree: { readonly patientId: string; readonly annotation: string }): Promise<void> {
  const reponse = await api.post(`${ADRESSE_API}${LISTES_TRAVAIL}/${liste}/usagers`, {
    headers: { Authorization: `Bearer ${jeton(tenant)}` }, data: { ...entree, estRetire: false } });
  if (reponse.status() !== 201) throw new Error(`Ajout de l'usager refusé : ${String(reponse.status())} ${await reponse.text()}`);
}

interface SuiviLu { readonly estSuivi: boolean; readonly responsable?: string | null }
interface DestinatairesLus { readonly elements: readonly { readonly id: string; readonly nom: string }[] }

/**
 * Prépare le transfert du suivi (VM-09) : l'usager est pris en charge s'il ne l'est pas (le tenant de démonstration garde l'état
 * des tirs précédents), puis rend le nom d'une personne habilitée autre que le responsable courant, ou `null` s'il n'y en a aucune.
 */
export async function destinataireDuTransfert(api: APIRequestContext, tenant: string, patient: string): Promise<string | null> {
  const autorisation = { Authorization: `Bearer ${jeton(tenant)}` };
  const chemin = `${ADRESSE_API}/api/v1/patients/${patient}/suivi`;
  if (!((await (await api.get(chemin, { headers: autorisation })).json()) as SuiviLu).estSuivi) {
    const prise = await api.post(chemin, { headers: autorisation, data: {} });
    if (prise.status() !== 201) throw new Error(`Prise en charge refusée : ${String(prise.status())} ${await prise.text()}`);
  }
  const courant = ((await (await api.get(chemin, { headers: autorisation })).json()) as SuiviLu).responsable;
  const reponse = await api.get(`${ADRESSE_API}/api/v1/suivi/destinataires?page=1&taille=100`, { headers: autorisation });
  if (reponse.status() !== 200) throw new Error(`Lecture des destinataires refusée : ${String(reponse.status())}`);
  return ((await reponse.json()) as DestinatairesLus).elements.find((personne) => personne.nom !== courant)?.nom ?? null;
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
