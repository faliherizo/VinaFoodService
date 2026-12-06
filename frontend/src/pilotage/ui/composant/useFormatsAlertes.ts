import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Alerte, FacteurAlerte } from "../../domaine/modele/Alerte";
import { formeValeur } from "../../domaine/regle/alertes";

/** Libellés et valeurs écrites des alertes dans la langue de l'interface. */
export interface FormatsAlertes {
  readonly t: ReturnType<typeof useTranslation>["t"];
  readonly date: (iso: string) => string;
  readonly facteur: (facteur: FacteurAlerte) => string;
  /** « Critique : Farine tout usage, date limite, Camp nord. » */
  readonly phrase: (alerte: Alerte) => string;
}

export function useFormatsAlertes(): FormatsAlertes {
  const { t, i18n } = useTranslation();
  const date = (iso: string) => formaterDateCivile(iso, i18n.language);
  const facteur = ({ valeur }: FacteurAlerte) => {
    const forme = formeValeur(valeur);
    if (forme === "date") return date(valeur);
    return forme === "nombre" ? formaterNombre(Number(valeur), i18n.language) : valeur;
  };
  const phrase = (alerte: Alerte) => t("pilotage.alertes.phrase", { gravite: t(`pilotage.alertes.gravite.${alerte.gravite}`),
    nom: alerte.nomObjet, type: t(`pilotage.alertes.type.${alerte.type}`).toLocaleLowerCase(i18n.language), site: alerte.nomSite });
  return { t, date, facteur, phrase };
}
