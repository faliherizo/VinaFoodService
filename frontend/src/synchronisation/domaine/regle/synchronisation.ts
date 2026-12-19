import type {
  Bandeau, ChargeOperation, ChoixConflit, EtatSynchronisation, OperationLocale, PaquetSite, ReceptionPaquet, RepasHorsLigne,
  ResultatSynchronisation,
} from "../modele/Synchronisation";

/** Au plus 100 saisies par lot envoyé (borne du serveur). */
export const TAILLE_LOT = 100;

export function estExpire(paquet: PaquetSite | null, maintenant: Date): boolean {
  return paquet !== null && Date.parse(paquet.validite.valideJusquau) <= maintenant.getTime();
}

export function enAttente(operations: readonly OperationLocale[]): readonly OperationLocale[] {
  return operations.filter((operation) => operation.statut === "EN_ATTENTE");
}

export function enConflit(operations: readonly OperationLocale[]): readonly OperationLocale[] {
  return operations.filter((operation) => operation.statut === "CONFLIT");
}

/** État du bandeau (maquette 16) : les données expirées priment, puis la synchronisation en cours, un conflit, le réseau. */
export function bandeau(etat: EtatSynchronisation, maintenant: Date): Bandeau {
  const compte = { enAttente: enAttente(etat.operations).length, conflits: enConflit(etat.operations).length, faites: 0, total: 0 };
  if (estExpire(etat.paquet, maintenant)) return { genre: "expire", ...compte };
  if (etat.progression !== null) return { genre: "synchronisation", ...compte, ...etat.progression };
  if (compte.conflits > 0) return { genre: "conflit", ...compte };
  return { genre: etat.estEnLigne ? "en-ligne" : "hors-ligne", ...compte };
}

/**
 * Version de la réception attendue par un nouveau constat : celle des données téléchargées, plus un par constat de la même
 * réception encore en attente (chacun l'incrémentera à son rejeu, dans l'ordre).
 */
export function versionAttendue(paquet: PaquetSite, operations: readonly OperationLocale[], commandeId: string): number {
  const lue = paquet.receptions.find((reception) => reception.commandeId === commandeId)?.version ?? 0;
  return lue + enAttente(operations).filter((operation) => operation.charge.type === "CONSTAT_RECEPTION"
    && operation.charge.constat.commandeId === commandeId).length;
}

/** Les résultats du serveur appliqués aux saisies envoyées ; une saisie sans résultat reste en attente. */
export function appliquerResultats(operations: readonly OperationLocale[], resultats: readonly ResultatSynchronisation[]):
  readonly OperationLocale[] {
  const parCle = new Map(resultats.map((resultat) => [resultat.operationId, resultat]));
  return operations.map((operation) => {
    const resultat = parCle.get(operation.id);
    return resultat === undefined ? operation
      : { ...operation, statut: resultat.statut, code: resultat.code, conflit: resultat.conflit };
  });
}

/**
 * Résolution explicite d'un conflit (ADR 0102) : garder celle du serveur abandonne la saisie ; garder la mienne la rejoue sous une
 * nouvelle clé, sur la donnée du serveur relue (version de la réception, instant de lecture du compte).
 */
export function resoudre(operation: OperationLocale, choix: ChoixConflit, contexte: { readonly cle: string;
  readonly paquet: PaquetSite; readonly operations: readonly OperationLocale[]; readonly maintenant: Date }): OperationLocale | null {
  if (choix === "serveur") return null;
  return { ...operation, id: contexte.cle, saisieLe: contexte.maintenant.toISOString(), statut: "EN_ATTENTE", code: null, conflit: null,
    charge: relue(operation.charge, contexte) };
}

/**
 * Charge rejouée sur la donnée du serveur relue : version de la réception d'un constat, instant de lecture d'un compte, d'une
 * production ou d'une sortie du congélateur. Les autres saisies ajoutent sans rien remplacer : elles ne sont jamais en conflit.
 */
function relue(charge: ChargeOperation, contexte: { readonly paquet: PaquetSite; readonly operations: readonly OperationLocale[];
  readonly maintenant: Date }): ChargeOperation {
  const luLe = contexte.maintenant.toISOString();
  switch (charge.type) {
    case "CONSTAT_RECEPTION":
      return { type: charge.type, constat: { ...charge.constat,
        versionLue: versionAttendue(contexte.paquet, contexte.operations, charge.constat.commandeId) } };
    case "COMPTE_INVENTAIRE":
      return { type: charge.type, compte: { ...charge.compte, luLe } };
    case "PRODUCTION_REPAS":
      return { type: charge.type, production: { ...charge.production, luLe } };
    case "SORTIE_CONGELATION":
      return { type: charge.type, sortie: { ...charge.sortie, luLe } };
    default:
      return charge;
  }
}

/** Saisies de la session les plus récentes d'abord (écran « Synchronisation »). */
export function saisiesRecentes(operations: readonly OperationLocale[]): readonly OperationLocale[] {
  return [...operations].sort((a, b) => b.saisieLe.localeCompare(a.saisieLe));
}

/** Valeur saisie sur la tablette : quantité livrée, comptée, produite (servie à défaut), portions ou quantité du lot. */
export function valeurLocale(operation: OperationLocale): number | null {
  const { charge } = operation;
  switch (charge.type) {
    case "CONSTAT_RECEPTION": return charge.constat.quantiteLivree;
    case "COMPTE_INVENTAIRE": return charge.compte.quantite;
    case "PRODUCTION_REPAS": return charge.production.produite ?? charge.production.servie;
    case "SURPLUS_REPAS": return charge.surplus.portions;
    case "CONGELATION_SURPLUS": return charge.congelation.portions;
    case "SORTIE_CONGELATION": return charge.sortie.portions;
    case "INSCRIPTION_LOT": return charge.lot.quantite;
  }
}

/**
 * Valeur du serveur relue dans les données du site (relues après chaque synchronisation) ; absente si rien n'y est encore saisi,
 * ou pour une saisie qui ajoute sans remplacer (surplus, mise au congélateur, lot).
 */
export function valeurServeur(operation: OperationLocale, paquet: PaquetSite | null): number | null {
  const { charge } = operation;
  if (paquet === null) return null;
  switch (charge.type) {
    case "COMPTE_INVENTAIRE": return compteServeur(paquet, charge.compte.denreeId);
    case "CONSTAT_RECEPTION": return constatServeur(paquet, charge.constat);
    case "PRODUCTION_REPAS": return productionServeur(paquet, charge.production);
    case "SORTIE_CONGELATION": return sortieServeur(paquet, charge.sortie.congelationId);
    default: return null;
  }
}

function compteServeur(paquet: PaquetSite, denreeId: string): number | null {
  return paquet.prise?.lignes.find((ligne) => ligne.denreeId === denreeId)?.quantite ?? null;
}

function constatServeur(paquet: PaquetSite, constat: { readonly commandeId: string; readonly denreeId: string }): number | null {
  return paquet.receptions.find((reception) => reception.commandeId === constat.commandeId)?.articles
    .find((article) => article.denreeId === constat.denreeId)?.livree ?? null;
}

function productionServeur(paquet: PaquetSite, repas: RepasHorsLigne): number | null {
  const ligne = paquet.production?.productions.find((production) => production.typeRepasId === repas.typeRepasId
    && production.recetteId === repas.recetteId);
  return ligne === undefined ? null : ligne.produite ?? ligne.servie;
}

function sortieServeur(paquet: PaquetSite, congelationId: string): number | null {
  return paquet.congelation?.auCongelateur.find((congele) => congele.congelationId === congelationId)?.restantes ?? null;
}

/** Dernière saisie du serveur d'un mets du jour : la version lue par une nouvelle saisie de production (ADR 0168). */
export function productionLue(paquet: PaquetSite, repas: Pick<RepasHorsLigne, "typeRepasId" | "recetteId">): string | null {
  return paquet.production?.productions.find((production) => production.typeRepasId === repas.typeRepasId
    && production.recetteId === repas.recetteId)?.saisieLe ?? null;
}

/** Instant ISO 8601 écrit selon la langue (date et heure courtes). */
export function formaterInstant(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
}

/**
 * Élément choisi dans une liste : les options d'un choix viennent de cette liste, un élément absent est donc une erreur de
 * programmation, jamais une saisie de la personne.
 */
export function choisi<T>(elements: readonly T[], estChoisi: (element: T) => boolean): T {
  const element = elements.find(estChoisi);
  if (element === undefined) throw new Error("Choix absent de la liste proposée.");
  return element;
}

/** Premier article d'une réception (choix par défaut du constat), vide si elle n'en attend aucun. */
export function premierArticle(reception: ReceptionPaquet): string {
  return reception.articles[0]?.denreeId ?? "";
}
