import { useTranslation } from "react-i18next";
import type { IndicateursControle, ReferencesControle } from "../../domaine/modele/ControlePrix";
import { useFormatDevise, useFormatNombre } from "./useFormatsControle";

interface Proprietes {
  readonly indicateurs: IndicateursControle;
  readonly parametres: ReferencesControle["parametres"];
}

/** Factures contrôlées, lignes en écart (avec les tolérances du tenant) et montant en écart de la semaine filtrée. */
export function IndicateursControlePrix({ indicateurs, parametres }: Proprietes) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const nombre = useFormatNombre();
  const seuil = t("controlePrix.indicateurs.seuil", { pourcentage: nombre(parametres.tolerancePourcentage),
    montant: devise(parametres.toleranceMontant, parametres.devise) });
  const cartes = [
    { cle: "factures", libelle: t("controlePrix.indicateurs.factures"), valeur: nombre(indicateurs.facturesControlees),
      precision: t("controlePrix.indicateurs.semaine") },
    { cle: "lignes", libelle: t("controlePrix.indicateurs.lignes"), valeur: nombre(indicateurs.lignesEnEcart), precision: seuil },
    { cle: "montant", libelle: t("controlePrix.indicateurs.montant"), valeur: devise(indicateurs.montantEnEcart, parametres.devise),
      precision: t("controlePrix.indicateurs.valeurAbsolue") },
  ];
  return (
    <ul className="indicateurs" aria-label={t("controlePrix.indicateurs.libelle")}>
      {cartes.map((carte) => (
        <li key={carte.cle} className="indicateur">
          <span className="indicateur-libelle">{carte.libelle}</span>
          <strong className="indicateur-valeur">{carte.valeur}</strong>
          <span className="indicateur-precision">{carte.precision}</span>
        </li>
      ))}
    </ul>
  );
}
