import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { Alerte, FacteurAlerte } from "../../domaine/modele/Alerte";
import { useFormatsAnomalies } from "./useFormatsAnomalies";

/** Libellés et valeurs écrites des alertes dans la langue de l'interface. */
export interface FormatsAlertes {
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly date: (iso: string) => string;
  /** Instant écrit en date et heure locales (émission d'un avis, VF-50). */
  readonly horodatage: (iso: string) => string;
  readonly facteur: (facteur: FacteurAlerte) => string;
  /** « Critique : Farine tout usage, date limite, Camp nord. » */
  readonly phrase: (alerte: Alerte) => string;
}

export function useFormatsAlertes(): FormatsAlertes {
  const { t, i18n } = useTranslation();
  const date = (iso: string) => formaterDateCivile(iso, i18n.language);
  /** Mêmes écritures que les facteurs d'anomalie : une alerte d'anomalie en reprend les facteurs (VF-31). */
  const { facteur } = useFormatsAnomalies();
  const phrase = (alerte: Alerte) => t("pilotage.alertes.phrase", { gravite: t(`pilotage.alertes.gravite.${alerte.gravite}`),
    nom: alerte.nomObjet, type: t(`pilotage.alertes.type.${alerte.type}`).toLocaleLowerCase(i18n.language), site: alerte.nomSite });
  const horodatage = (iso: string) => new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
  return { t, date, horodatage, facteur, phrase };
}
