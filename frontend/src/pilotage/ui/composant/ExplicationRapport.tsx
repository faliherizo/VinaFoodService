import { useId } from "react";
import type { RapportCouts } from "../../domaine/modele/Rapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly rapport: RapportCouts;
  readonly formats: FormatsRapport;
}

/** Facteurs publiés du rapport (ADR 0104) : méthode, dates des prix et des versions, ce qui n'a pu être chiffré ou valorisé. */
export function ExplicationRapport({ rapport, formats }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const { explication } = rapport;
  return (
    <section aria-labelledby={id} className="explication-rapport">
      <h3 id={id}>{t("pilotage.explication.titre")}</h3>
      <ul>
        {rapport.rapport === "SERVI" && <li>{t("pilotage.explication.methodeServi")}</li>}
        {rapport.rapport === "PERTES" && <li>{t("pilotage.explication.methodePertes")}</li>}
        {rapport.rapport === "SERVI" && (
          <li>{explication.dateReferenceB === null
            ? t("pilotage.explication.referenceA", { a: formats.date(explication.dateReferenceA) })
            : t("pilotage.explication.referenceAB", { a: formats.date(explication.dateReferenceA), b: formats.date(explication.dateReferenceB) })}</li>
        )}
        {rapport.rapport === "SERVI" && rapport.periodeB !== null && <li>{t("pilotage.explication.attribution")}</li>}
        {rapport.rapport === "SERVI" && <li>{t("pilotage.explication.metsNonChiffres", { count: explication.metsNonChiffres })}</li>}
        {rapport.rapport === "PERTES" && <li>{t("pilotage.explication.pertesNonValorisees", { count: explication.pertesNonValorisees })}</li>}
        {explication.repasExclus > 0 && <li>{t("pilotage.explication.repasExclus", { count: explication.repasExclus })}</li>}
      </ul>
    </section>
  );
}
