import { useTranslation } from "react-i18next";
import type { Taxe } from "../../domaine/modele/Locataire";

interface Proprietes {
  readonly taxes: readonly Taxe[];
  readonly onModifier: (taxe: Taxe) => void;
}

/** Taxes de la plateforme (MT-10 c, UI-58) : code, libellé, taux, rang, état. */
export function TableauTaxes({ taxes, onModifier }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("plateforme.taxes.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("plateforme.taxes.colonne.code")}</th>
          <th scope="col">{t("plateforme.taxes.colonne.libelle")}</th>
          <th scope="col">{t("plateforme.taxes.colonne.taux")}</th>
          <th scope="col">{t("plateforme.taxes.colonne.ordre")}</th>
          <th scope="col">{t("plateforme.taxes.colonne.etat")}</th>
          <th scope="col">{t("plateforme.taxes.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {taxes.map((taxe) => (
          <tr key={taxe.id}>
            <td>{taxe.code}</td><td>{taxe.libelle}</td><td>{`${String(taxe.taux)} %`}</td><td>{taxe.ordre}</td>
            <td>{t(taxe.estActive ? "plateforme.taxes.active" : "plateforme.taxes.inactive")}</td>
            <td><button type="button" onClick={() => { onModifier(taxe); }} aria-label={t("plateforme.taxes.modifierNommee", { code: taxe.code })}>
              {t("plateforme.offres.modifier")}</button></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
