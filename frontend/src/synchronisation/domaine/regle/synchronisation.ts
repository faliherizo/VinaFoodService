import type {
  Bandeau, ChargeOperation, ChoixConflit, EtatSynchronisation, OperationLocale, PaquetSite, ReceptionPaquet, ResultatSynchronisation,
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

function relue(charge: ChargeOperation, contexte: { readonly paquet: PaquetSite; readonly operations: readonly OperationLocale[];
  readonly maintenant: Date }): ChargeOperation {
  if (charge.type === "COMPTE_INVENTAIRE") {
    return { type: charge.type, compte: { ...charge.compte, luLe: contexte.maintenant.toISOString() } };
  }
  return { type: charge.type, constat: { ...charge.constat,
    versionLue: versionAttendue(contexte.paquet, contexte.operations, charge.constat.commandeId) } };
}

/** Saisies de la session les plus récentes d'abord (écran « Synchronisation »). */
export function saisiesRecentes(operations: readonly OperationLocale[]): readonly OperationLocale[] {
  return [...operations].sort((a, b) => b.saisieLe.localeCompare(a.saisieLe));
}

/** Valeur saisie sur la tablette : quantité livrée d'un constat, quantité comptée d'un compte. */
export function valeurLocale(operation: OperationLocale): number {
  return operation.charge.type === "CONSTAT_RECEPTION" ? operation.charge.constat.quantiteLivree : operation.charge.compte.quantite;
}

/** Valeur du serveur relue dans les données du site (relues après chaque synchronisation) ; absente si rien n'y est encore saisi. */
export function valeurServeur(operation: OperationLocale, paquet: PaquetSite | null): number | null {
  if (operation.charge.type === "COMPTE_INVENTAIRE") {
    const { denreeId } = operation.charge.compte;
    return paquet?.prise?.lignes.find((ligne) => ligne.denreeId === denreeId)?.quantite ?? null;
  }
  const { commandeId, denreeId } = operation.charge.constat;
  return paquet?.receptions.find((reception) => reception.commandeId === commandeId)?.articles
    .find((article) => article.denreeId === denreeId)?.livree ?? null;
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
