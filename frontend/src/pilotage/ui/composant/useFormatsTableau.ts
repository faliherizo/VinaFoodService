import type { FacteurIndicateur, IndicateurTableau, ProfilTableau } from "../../domaine/modele/TableauDeBord";
import { periodiciteDuProfil } from "../../domaine/regle/tableauDeBord";
import type { FormatsRapport } from "./useFormatsRapport";

/** Facteurs du budget exprimés en montants de la devise de tenue (VF-52) ; les autres sont des nombres. */
const FACTEURS_MONTANTS: ReadonlySet<string> = new Set(["MONTANT", "BUDGET_ANNUEL", "BUDGET_AU_JOUR", "REALISE", "ENGAGE", "DISPONIBLE"]);

/** Formats propres au tableau de bord, bâtis sur ceux des rapports : valeur selon l'unité, horizon en mots. */
export interface FormatsTableau {
  readonly rapport: FormatsRapport;
  /** Valeur dans l'unité de l'indicateur : dollars, nombre, ou nombre de personnes. */
  readonly valeur: (indicateur: IndicateurTableau, valeur: number) => string;
  /** Valeur d'un facteur publié : montant dans la devise de l'indicateur (dollars canadiens à défaut), sinon nombre. */
  readonly facteur: (indicateur: IndicateurTableau, facteur: FacteurIndicateur) => string;
  /** Période de l'indicateur : celle du profil, « aujourd'hui », ou « au 5 décembre 2026 ». */
  readonly horizon: (indicateur: IndicateurTableau, profil: ProfilTableau) => string;
}

/** `langue` : celle de l'interface, pour écrire un montant dans une devise de tenue autre que le dollar canadien. */
export function formatsTableau(rapport: FormatsRapport, langue: string): FormatsTableau {
  const { t } = rapport;
  const montant = (devise: string | null, valeur: number) => devise === null ? rapport.montant(valeur)
    : new Intl.NumberFormat(langue, { style: "currency", currency: devise }).format(valeur);
  return {
    rapport,
    valeur: (indicateur, valeur) => {
      switch (indicateur.unite) {
        case "MONTANT":
          return rapport.montant(valeur);
        case "PERSONNES":
          return t("pilotage.tableauDeBord.personnes", { count: valeur, nombre: rapport.nombre(valeur) });
        case "NOMBRE":
          return rapport.nombre(valeur);
        case "POURCENTAGE":
          return rapport.pourcentage(valeur);
      }
    },
    facteur: (indicateur, facteur) => FACTEURS_MONTANTS.has(facteur.code) ? montant(indicateur.devise, facteur.valeur)
      : rapport.nombre(facteur.valeur),
    horizon: (indicateur, profil) => {
      switch (indicateur.horizon) {
        case "PERIODE":
          return rapport.periode(periodiciteDuProfil(profil), indicateur.periode);
        case "JOUR":
          return t("pilotage.tableauDeBord.horizon.jour");
        case "INSTANT":
          return t("pilotage.tableauDeBord.horizon.instant", { date: rapport.date(indicateur.periode.debut) });
      }
    },
  };
}
