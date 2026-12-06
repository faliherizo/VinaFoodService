import { useTranslation } from "react-i18next";
import type { Axe, LigneRapport, Periode, Periodicite } from "../../domaine/modele/Rapport";
import { descripteurPeriode } from "../../domaine/regle/rapports";

const CENT = 100;

type Traduction = ReturnType<typeof useTranslation>["t"];

/** Date ISO lue comme un jour civil local (jamais décalée par le fuseau). */
function jourLocal(iso: string): Date {
  const [annee = 0, mois = 1, jour = 1] = iso.split("-").map(Number);
  return new Date(annee, mois - 1, jour);
}

export interface FormatsRapport {
  readonly t: Traduction;
  readonly montant: (valeur: number) => string;
  /** Montant signé visible : « +0,28 $ », « −0,05 $ ». */
  readonly montantSigne: (valeur: number) => string;
  readonly nombre: (valeur: number) => string;
  /** Pourcentage signé visible (« +5,2 % ») ; `valeur` est déjà en pour cent. */
  readonly pourcentageSigne: (valeur: number) => string;
  /** Pourcentage sans signe, pour le nom accessible. */
  readonly pourcentage: (valeur: number) => string;
  readonly date: (iso: string) => string;
  readonly periode: (periodicite: Periodicite, periode: Periode) => string;
  readonly libelleLigne: (axe: Axe, ligne: LigneRapport) => string;
}

/** Formats des rapports dans la langue de l'interface : dollars canadiens, nombres, dates et périodes en toutes lettres. */
export function useFormatsRapport(): FormatsRapport {
  const { t, i18n } = useTranslation();
  const langue = i18n.language;
  const dollars = new Intl.NumberFormat(langue, { style: "currency", currency: "CAD" });
  const signes = new Intl.NumberFormat(langue, { style: "currency", currency: "CAD", signDisplay: "exceptZero" });
  const nombres = new Intl.NumberFormat(langue, { maximumFractionDigits: 1 });
  const pourcents = new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1 });
  const pourcentsSignes = new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1, signDisplay: "exceptZero" });
  const jours = new Intl.DateTimeFormat(langue, { day: "numeric", month: "long", year: "numeric" });
  const mois = new Intl.DateTimeFormat(langue, { month: "long", year: "numeric" });
  return {
    t,
    montant: (valeur) => dollars.format(valeur),
    montantSigne: (valeur) => signes.format(valeur),
    nombre: (valeur) => nombres.format(valeur),
    pourcentageSigne: (valeur) => pourcentsSignes.format(valeur / CENT),
    pourcentage: (valeur) => pourcents.format(valeur / CENT),
    date: (iso) => jours.format(jourLocal(iso)),
    periode: (periodicite, periode) => {
      const descripteur = descripteurPeriode(periodicite, periode);
      switch (descripteur.cle) {
        case "jour":
        case "semaine":
          return t(`pilotage.periode.${descripteur.cle}`, { date: jours.format(jourLocal(descripteur.date)) });
        case "mois":
          return mois.format(jourLocal(descripteur.date));
        case "trimestre":
          return t("pilotage.periode.trimestre", { numero: descripteur.numero, annee: descripteur.annee });
        case "annee":
          return descripteur.annee;
      }
    },
    libelleLigne: (axe, ligne) => ligne.libelle ?? t(`pilotage.ligne.sansLibelle.${axe}`),
  };
}
