import { useId } from "react";
import type { Explication, RapportCouts, TypeRapport } from "../../domaine/modele/Rapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly rapport: RapportCouts;
  readonly formats: FormatsRapport;
}

const METHODES: Readonly<Record<TypeRapport, string>> = { SERVI: "methodeServi", PERTES: "methodePertes", ACHATS: "methodeAchats",
  VALEUR_INVENTAIRE: "methodeValeurInventaire", COUT_CONVIVE: "methodeCoutConvive" };

/** Clés des jours de référence : ceux des prix et des versions (portions servies), ceux de la valeur (inventaire). */
const REFERENCES: Partial<Record<TypeRapport, readonly [string, string]>> = { SERVI: ["referenceA", "referenceAB"],
  VALEUR_INVENTAIRE: ["referenceInventaire", "referenceInventaireAB"] };

function reference(type: TypeRapport, explication: Explication, formats: FormatsRapport): string | null {
  const cles = REFERENCES[type];
  if (cles === undefined) return null;
  const a = formats.date(explication.dateReferenceA);
  return explication.dateReferenceB === null ? formats.t(`pilotage.explication.${cles[0]}`, { a })
    : formats.t(`pilotage.explication.${cles[1]}`, { a, b: formats.date(explication.dateReferenceB) });
}

/**
 * Ce qui n'a pu être chiffré, valorisé ou mesuré : mets sans coût, pertes non valorisées, jours estimés, repas écartés ; tranches de
 * prestataire lues quand les faits sont attribués au prestataire de leur date (VF-98).
 */
function lacunes(rapport: RapportCouts, formats: FormatsRapport): readonly string[] {
  const { explication } = rapport;
  const cle = (nom: string, count: number) => formats.t(`pilotage.explication.${nom}`, { count });
  return [
    rapport.rapport === "SERVI" ? cle("metsNonChiffres", explication.metsNonChiffres) : null,
    rapport.rapport === "PERTES" ? cle("pertesNonValorisees", explication.pertesNonValorisees) : null,
    explication.joursPresencesPrevues > 0 ? cle("joursPresencesPrevues", explication.joursPresencesPrevues) : null,
    explication.repasExclus > 0 ? cle("repasExclus", explication.repasExclus) : null,
    explication.tranches > 0 ? cle("tranches", explication.tranches) : null,
  ].filter((ligne) => ligne !== null);
}

/**
 * Facteurs publiés du rapport (ADR 0104) : méthode, jours de référence, ce qui n'a pu être chiffré ou valorisé ; jours comptés en
 * présences prévues pour le coût par convive (VF-51, ADR 0179).
 */
export function ExplicationRapport({ rapport, formats }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const attribution = rapport.rapport === "SERVI" && rapport.periodeB !== null ? t("pilotage.explication.attribution") : null;
  const lignes = [t(`pilotage.explication.${METHODES[rapport.rapport]}`), reference(rapport.rapport, rapport.explication, formats),
    attribution, ...lacunes(rapport, formats)].filter((ligne) => ligne !== null);
  return (
    <section aria-labelledby={id} className="explication-rapport">
      <h3 id={id}>{t("pilotage.explication.titre")}</h3>
      <ul>
        {lignes.map((ligne) => <li key={ligne}>{ligne}</li>)}
      </ul>
    </section>
  );
}
