import type { IndicateurTableau, ProfilTableau } from "../../domaine/modele/TableauDeBord";
import { periodiciteDuProfil } from "../../domaine/regle/tableauDeBord";
import type { FormatsRapport } from "./useFormatsRapport";

/** Formats propres au tableau de bord, bâtis sur ceux des rapports : valeur selon l'unité, horizon en mots. */
export interface FormatsTableau {
  readonly rapport: FormatsRapport;
  /** Valeur dans l'unité de l'indicateur : dollars, nombre, ou nombre de personnes. */
  readonly valeur: (indicateur: IndicateurTableau, valeur: number) => string;
  /** Période de l'indicateur : celle du profil, « aujourd'hui », ou « au 5 décembre 2026 ». */
  readonly horizon: (indicateur: IndicateurTableau, profil: ProfilTableau) => string;
}

export function formatsTableau(rapport: FormatsRapport): FormatsTableau {
  const { t } = rapport;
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
      }
    },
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
