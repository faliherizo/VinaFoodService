import { ADRESSE_API, jeton, jetonSujet } from "./api";
import type { APIRequestContext } from "./session";
import { INDEX_EXIGENCES, POPULATION_ADMINISTRATEUR, POPULATIONS_ESSAI } from "./donnees";

/**
 * Populations des scénarios par exigence (VF-37) : un utilisateur par rôle par défaut du gabarit de tenant (permissions de
 * `pentest/donnees/populations.json`, tirées de la matrice des opérations par rôle), rattaché à son organisation (donneur d'ordre,
 * prestataire de démonstration affecté au seul camp, fournisseur de démonstration). Installation idempotente : les tirs parallèles
 * et répétés retrouvent le rôle, l'utilisateur et le rattachement déjà en place.
 */
const ACCES = "/api/v1/acces";
/** Un rôle ne change pas de permissions : un changement de `populations.json` exige une nouvelle version. */
const VERSION = "v1";
const PARTENAIRES: Readonly<Record<string, string | undefined>> = {
  prestataire: INDEX_EXIGENCES.constantes["prestataire"], fournisseur: INDEX_EXIGENCES.constantes["fournisseur"],
};

const sujetDe = (code: string) => `e2e-ef-${code}`;

async function appeler(api: APIRequestContext, requete: { readonly methode: string; readonly chemin: string; readonly corps?: object }) {
  return api.fetch(`${ADRESSE_API}${requete.chemin}`, {
    method: requete.methode, headers: { Authorization: `Bearer ${jeton(INDEX_EXIGENCES.tenant)}` }, data: requete.corps,
  });
}

async function lire<T>(api: APIRequestContext, chemin: string): Promise<T> {
  const reponse = await appeler(api, { methode: "GET", chemin });
  if (reponse.status() !== 200) throw new Error(`${chemin} : ${String(reponse.status())} ${await reponse.text()}`);
  return (await reponse.json()) as T;
}

/** Crée l'élément, ou le retrouve si un tir parallèle l'a créé entre-temps (409). */
async function creerOuRetrouver(api: APIRequestContext, creation: { readonly chemin: string; readonly corps: object },
  retrouver: () => Promise<string | undefined>): Promise<string> {
  const existant = await retrouver();
  if (existant !== undefined) return existant;
  const reponse = await appeler(api, { methode: "POST", ...creation });
  if (reponse.status() === 201) return ((await reponse.json()) as { id: string }).id;
  const apres = await retrouver();
  if (reponse.status() === 409 && apres !== undefined) return apres;
  throw new Error(`${creation.chemin} : ${String(reponse.status())} ${await reponse.text()}`);
}

async function role(api: APIRequestContext, code: string, permissions: readonly string[]): Promise<string> {
  const retrouver = async () => (await lire<readonly { id: string; code: string }[]>(api, `${ACCES}/roles`))
    .find((candidat) => candidat.code === code)?.id;
  return creerOuRetrouver(api, { chemin: `${ACCES}/roles`, corps: { code, nom: `Essai e2e ${code}`, permissions } }, retrouver);
}

async function utilisateurDuSujet(api: APIRequestContext, sujet: string): Promise<string | undefined> {
  for (let page = 1; ; page += 1) {
    const lus = await lire<{ elements: readonly { id: string; sujet: string }[]; totalPages: number }>(api,
      `${ACCES}/utilisateurs?page=${String(page)}&taille=100`);
    const trouve = lus.elements.find((candidat) => candidat.sujet === sujet);
    if (trouve !== undefined || page >= lus.totalPages) return trouve?.id;
  }
}

async function attribuer(api: APIRequestContext, utilisateur: string, roleId: string): Promise<void> {
  const chemin = `${ACCES}/utilisateurs/${utilisateur}/attributions`;
  const attributions = await lire<readonly { roleId?: string; role?: { id: string } }[]>(api, chemin);
  if (attributions.some((attribution) => (attribution.roleId ?? attribution.role?.id) === roleId)) return;
  const reponse = await appeler(api, { methode: "POST", chemin, corps: { roleId } });
  if (![201, 409].includes(reponse.status())) throw new Error(`${chemin} : ${String(reponse.status())} ${await reponse.text()}`);
}

async function rattacher(api: APIRequestContext, utilisateur: string, organisation: string): Promise<void> {
  const chemin = `${ACCES}/utilisateurs/${utilisateur}/organisation`;
  const partenaire = PARTENAIRES[organisation];
  // Le donneur d'ordre est un rattachement explicite (ADR 0201) : sans rattachement, l'utilisateur n'a aucun accès.
  const reponse = await appeler(api, { methode: "PUT", chemin, corps: partenaire === undefined ? { donneurOrdre: true } : { partenaireId: partenaire } });
  if (reponse.status() >= 300) throw new Error(`${chemin} : ${String(reponse.status())}`);
}

async function installer(api: APIRequestContext, code: string): Promise<string> {
  const population = POPULATIONS_ESSAI.find((candidate) => candidate.code === code);
  if (population === undefined) throw new Error(`Population inconnue : ${code}`);
  const sujet = sujetDe(code);
  const utilisateur = await creerOuRetrouver(api, { chemin: `${ACCES}/utilisateurs`, corps: { sujet, nomAffiche: `Essai e2e ${code}` } },
    () => utilisateurDuSujet(api, sujet));
  await attribuer(api, utilisateur, await role(api, `e2e-ef-${VERSION}-${code}`, population.permissions));
  await rattacher(api, utilisateur, population.organisation);
  return jetonSujet(INDEX_EXIGENCES.tenant, sujet);
}

const installees = new Map<string, Promise<string>>();

/** Jeton de la population (installée au premier besoin du processus) ; l'administratrice est le sujet de démonstration. */
export function jetonPopulation(api: APIRequestContext, code: string): Promise<string> {
  if (code === POPULATION_ADMINISTRATEUR) return Promise.resolve(jeton(INDEX_EXIGENCES.tenant));
  const deja = installees.get(code);
  if (deja !== undefined) return deja;
  const installation = installer(api, code);
  installees.set(code, installation);
  return installation;
}
