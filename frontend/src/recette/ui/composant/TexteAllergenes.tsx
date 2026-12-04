import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { AllergeneRecette, Reference } from "../../domaine/modele/Recette";
import { allergenesDe } from "../../domaine/regle/references";

interface Proprietes {
  readonly allergenes: readonly AllergeneRecette[];
  readonly references: readonly Reference[];
}

/** Allergènes en toutes lettres avec leur présence (« Contient : Lait · Traces : Noix »), jamais par la seule couleur (CA-18). */
export function TexteAllergenes({ allergenes, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const contenus = allergenesDe(allergenes, "CONTIENT", references, i18n.language);
  const traces = allergenesDe(allergenes, "TRACES", references, i18n.language);
  const parties = [
    ...(contenus.length > 0 ? [t("recette.allergenes.contient", { liste: formaterListe(contenus, i18n.language) })] : []),
    ...(traces.length > 0 ? [t("recette.allergenes.traces", { liste: formaterListe(traces, i18n.language) })] : []),
  ];
  return <>{parties.length === 0 ? t("recette.allergenes.aucun") : parties.join(" · ")}</>;
}
