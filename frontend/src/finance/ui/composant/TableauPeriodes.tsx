import { useTranslation } from "react-i18next";
import type { PeriodeConsommation } from "../../domaine/modele/Budgets";
import { useFormatDevise, useFormatJour } from "./useFormatsControle";

/** Information consolidée par période selon la fréquence choisie (EF-53) : budget, réel et engagé de chaque période. */
export function TableauPeriodes({ periodes, devise }: { readonly periodes: readonly PeriodeConsommation[]; readonly devise: string }) {
  const { t } = useTranslation();
  const montant = useFormatDevise();
  const jour = useFormatJour();
  const colonnes = { periode: t("budgets.periodes.colonne.periode"), budget: t("budgets.periodes.colonne.budget"),
    realise: t("budgets.periodes.colonne.realise"), engage: t("budgets.periodes.colonne.engage") };
  if (periodes.length === 0) return <p>{t("budgets.periodes.vide")}</p>;
  return (
    <table className="tableau-controle">
      <caption className="visuellement-masque">{t("budgets.periodes.titre")}</caption>
      <thead><tr>{Object.entries(colonnes).map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr></thead>
      <tbody>
        {periodes.map((periode) => (
          <tr key={periode.code}>
            <th scope="row" data-libelle={colonnes.periode}>
              <span className="valeur-principale">{periode.code}</span>
              <span className="precision">{t("budgets.periodes.du", { du: jour(periode.du), au: jour(periode.au) })}</span>
            </th>
            <td data-libelle={colonnes.budget} className="montant">{montant(periode.budget, devise)}</td>
            <td data-libelle={colonnes.realise} className="montant">{montant(periode.realise, devise)}</td>
            <td data-libelle={colonnes.engage} className="montant">{montant(periode.engage, devise)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
