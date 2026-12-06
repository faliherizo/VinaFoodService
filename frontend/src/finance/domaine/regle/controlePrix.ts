import type { DemandeDeLigne, Demande, EtatDemande, LigneControlee, NatureDemande, StatutLigneControlee } from "../modele/ControlePrix";

const JOUR_MS = 86_400_000;
const FORMAT_SEMAINE = /^(\d{4})-W(\d{2})$/;

/** Semaine ISO 8601 (`AAAA-Www`) d'un jour civil : la semaine du jeudi qui la porte. */
export function semaineIso(jour: Date): string {
  const date = new Date(Date.UTC(jour.getUTCFullYear(), jour.getUTCMonth(), jour.getUTCDate()));
  const rangJour = date.getUTCDay() === 0 ? 7 : date.getUTCDay();
  date.setUTCDate(date.getUTCDate() + 4 - rangJour);
  const debutAnnee = Date.UTC(date.getUTCFullYear(), 0, 1);
  const numero = Math.ceil(((date.getTime() - debutAnnee) / JOUR_MS + 1) / 7);
  return `${String(date.getUTCFullYear())}-W${String(numero).padStart(2, "0")}`;
}

/** Une semaine ISO bien formée (`AAAA-Www`, de 01 à 53, existante dans son année). */
export function estSemaineValide(semaine: string): boolean {
  const correspondance = FORMAT_SEMAINE.exec(semaine);
  if (correspondance === null) return false;
  const numero = Number(correspondance[2]);
  return numero >= 1 && numero <= 53 && semaineIso(lundiDe(semaine)) === semaine;
}

/** Lundi (UTC) d'une semaine ISO bien formée. */
export function lundiDe(semaine: string): Date {
  const [annee, numero] = semaine.split("-W").map(Number) as [number, number];
  const quatreJanvier = new Date(Date.UTC(annee, 0, 4));
  const rang = quatreJanvier.getUTCDay() === 0 ? 7 : quatreJanvier.getUTCDay();
  return new Date(quatreJanvier.getTime() + ((numero - 1) * 7 - (rang - 1)) * JOUR_MS);
}

/** La semaine décalée de `semaines` (négatif : antérieure). */
export function decalerSemaine(semaine: string, semaines: number): string {
  return semaineIso(new Date(lundiDe(semaine).getTime() + semaines * 7 * JOUR_MS));
}

/** Ce que la colonne « Suite » montre d'une ligne : un bouton de demande, la demande qui la porte, ou son statut. */
export type SuiteLigne =
  | { readonly type: "demander"; readonly nature: NatureDemande }
  | { readonly type: "demande"; readonly demande: DemandeDeLigne }
  | { readonly type: "statut"; readonly statut: StatutLigneControlee };

/** Une ligne en écart sans demande se demande si l'utilisateur saisit ; sinon on montre sa demande ou son statut. */
export function suiteDe(ligne: LigneControlee, peutSaisir: boolean): SuiteLigne {
  if (ligne.demande !== null) return { type: "demande", demande: ligne.demande };
  if (peutSaisir && ligne.statut === "EN_ECART" && ligne.suite !== null) return { type: "demander", nature: ligne.suite };
  return { type: "statut", statut: ligne.statut };
}

/** Signe lu d'un écart : « plus », « moins » ou nul. */
export function signe(montant: number): "plus" | "moins" | "nul" {
  if (montant > 0) return "plus";
  return montant < 0 ? "moins" : "nul";
}

/** Écart de quantité : facturée et reçue diffèrent (réception attestée seulement). */
export function aUnEcartDeQuantite(ligne: LigneControlee): boolean {
  return ligne.quantiteRecue !== null && ligne.quantiteRecue !== ligne.quantiteFacturee;
}

/** Actions d'une demande selon son état et les permissions de l'utilisateur. */
export interface ActionsDemande {
  readonly emettre: boolean;
  readonly repondre: boolean;
  readonly regler: boolean;
}

const ACTIONS: Readonly<Record<EtatDemande, (saisir: boolean, emettre: boolean) => ActionsDemande>> = {
  BROUILLON: (_saisir, emettre) => ({ emettre, repondre: false, regler: false }),
  EMISE: (saisir) => ({ emettre: false, repondre: saisir, regler: false }),
  ACCEPTEE: (saisir) => ({ emettre: false, repondre: false, regler: saisir }),
  REFUSEE: () => ({ emettre: false, repondre: false, regler: false }),
  REGLEE: () => ({ emettre: false, repondre: false, regler: false }),
};

export function actionsDe(demande: Demande, peutSaisir: boolean, peutEmettre: boolean): ActionsDemande {
  return ACTIONS[demande.etat](peutSaisir, peutEmettre);
}
