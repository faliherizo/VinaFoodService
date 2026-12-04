import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { AllergeneDenree, Reference } from "../../domaine/modele/Denree";
import { allergenesDe } from "../../domaine/regle/references";

interface Proprietes {
  readonly allergenes: readonly AllergeneDenree[];
  readonly references: readonly Reference[];
}

/** Allergènes en texte, jamais par un pictogramme seul : ceux contenus, puis « peut contenir : … » (traces). */
export function TexteAllergenes({ allergenes, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const contenus = allergenesDe(allergenes, "CONTIENT", references, i18n.language);
  const traces = allergenesDe(allergenes, "TRACES", references, i18n.language);
  const parties = [
    ...(contenus.length > 0 ? [t("catalogue.allergenes.contient", { liste: formaterListe(contenus, i18n.language) })] : []),
    ...(traces.length > 0 ? [t("catalogue.allergenes.peutContenir", { liste: formaterListe(traces, i18n.language) })] : []),
  ];
  return <>{parties.length === 0 ? t("catalogue.allergenes.aucun") : parties.join(" · ")}</>;
}
