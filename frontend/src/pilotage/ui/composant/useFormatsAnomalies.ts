import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { FacteurAlerte } from "../../domaine/modele/Alerte";
import type { Anomalie } from "../../domaine/modele/Anomalie";
import { formeFacteur } from "../../domaine/regle/anomalies";

/** Facteurs dont la valeur est un code à traduire (type d'anomalie, règle d'incohérence). */
const CODES_TRADUITS: Readonly<Record<string, string>> = { TYPE_ANOMALIE: "pilotage.anomalies.type", REGLE: "pilotage.anomalies.regle" };

/** Libellés et valeurs écrites des anomalies dans la langue de l'interface. */
export interface FormatsAnomalies {
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly date: (iso: string) => string;
  readonly facteur: (facteur: FacteurAlerte) => string;
  /** « Écart hors norme : Dîner du 3 décembre 2026, Camp Lac-Vert. » */
  readonly phrase: (anomalie: Anomalie) => string;
}

/** Valeur écrite d'un facteur d'anomalie : code traduit, instant ou date complets, nombre local, oui ou non, texte tel quel. */
export function useFormatsAnomalies(): FormatsAnomalies {
  const { t, i18n } = useTranslation();
  const langue = i18n.language;
  const date = (iso: string) => formaterDateCivile(iso, langue);
  const instant = new Intl.DateTimeFormat(langue, { dateStyle: "long", timeStyle: "short" });
  const facteur = ({ code, valeur }: FacteurAlerte) => {
    const prefixe = CODES_TRADUITS[code];
    if (prefixe !== undefined) return t(`${prefixe}.${valeur}`, { defaultValue: valeur });
    const ecritures = { instant: () => instant.format(new Date(valeur)), date: () => date(valeur),
      nombre: () => formaterNombre(Number(valeur), langue), booleen: () => t(valeur === "true" ? "pilotage.anomalies.oui" : "pilotage.anomalies.non"),
      texte: () => valeur };
    return ecritures[formeFacteur(valeur)]();
  };
  const phrase = (anomalie: Anomalie) => t("pilotage.anomalies.phrase", { type: t(`pilotage.anomalies.type.${anomalie.type}`),
    nom: anomalie.nomObjet, jour: date(anomalie.jour), site: anomalie.nomSite });
  return { t, date, facteur, phrase };
}
