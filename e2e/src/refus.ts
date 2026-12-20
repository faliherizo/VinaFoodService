import { ADRESSE_API, jetonSujet } from "./api";
import type { APIRequestContext } from "./session";
import type { Refus } from "./donnees";

/** Organisations d'un jeu de refus : celle qui possède les données et sa voisine (isolation, réponse 404 attendue). */
export interface Organisations { readonly proprietaire: string; readonly voisine: string }

/** Préparations nommées d'un jeu : chacune rend la valeur d'une cible « {cle} » des chemins et corps (Arrange). */
export type Preparations = Readonly<Record<string, () => Promise<string>>>;

const CIBLE = /\{(\w+)\}/g;

/** Mémorise une préparation : plusieurs cibles d'un même tir partagent la même installation, le même catalogue. */
export function une<T>(preparer: () => Promise<T>): () => Promise<T> {
  let resultat: Promise<T> | undefined;
  return () => {
    resultat ??= preparer();
    return resultat;
  };
}

function cles(refus: Refus): string[] {
  const texte = `${refus.chemin} ${JSON.stringify(refus.corps ?? null)}`;
  return [...new Set([...texte.matchAll(CIBLE)].map((trouve) => trouve[1] ?? ""))];
}

/** Prépare seulement les cibles que la demande refusée emploie, et rend leurs valeurs. */
export async function preparerCibles(refus: Refus, preparations: Preparations): Promise<Readonly<Record<string, string>>> {
  const cibles: Record<string, string> = {};
  for (const cle of cles(refus)) {
    const preparer = preparations[cle];
    if (preparer === undefined) throw new Error(`Cible « ${cle} » sans préparation (${refus.action})`);
    cibles[cle] = await preparer();
  }
  return cibles;
}

function remplir(texte: string, cibles: Readonly<Record<string, string>>): string {
  return texte.replace(CIBLE, (_, cle: string) => cibles[cle] ?? "");
}

/** Envoie la demande décrite par le jeu, au nom du sujet et de l'organisation qu'il désigne. */
export function envoyerDemande(api: APIRequestContext, organisations: Organisations,
  demande: { readonly refus: Refus; readonly cibles: Readonly<Record<string, string>> }) {
  const { refus, cibles } = demande;
  const tenant = organisations[refus.organisation];
  const corps = refus.corps === undefined ? undefined : JSON.parse(remplir(JSON.stringify(refus.corps), cibles)) as unknown;
  return api.fetch(`${ADRESSE_API}${remplir(refus.chemin, cibles)}`, {
    method: refus.methode, headers: { Authorization: `Bearer ${jetonSujet(tenant, refus.sujet)}` }, data: corps,
  });
}
