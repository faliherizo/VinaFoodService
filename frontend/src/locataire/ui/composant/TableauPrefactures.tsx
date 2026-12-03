import { useTranslation } from "react-i18next";
import type { Prefacture } from "../../domaine/modele/Locataire";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly prefactures: readonly Prefacture[];
  readonly onValider: (prefacture: Prefacture) => void;
}

/** Lignes et taxes d'une préfacture, avec leurs montants. */
function Detail({ prefacture }: { readonly prefacture: Prefacture }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  return (
    <ul>
      {prefacture.lignes.map((ligne) => <li key={`${ligne.type}-${ligne.reference}`}>
        {`${t(`plateforme.prefactures.nature.${ligne.type}`)} — ${ligne.reference} × ${String(ligne.quantite)} : ${montant(ligne.montant)}`}</li>)}
      {prefacture.taxes.map((taxe) => <li key={taxe.code}>{`${taxe.libelle} (${String(taxe.taux)} %) : ${montant(taxe.montant)}`}</li>)}
    </ul>
  );
}

/** Préfactures d'une période (MT-10 c, UI-57) : détail des lignes et taxes, totaux, statut ; un brouillon se valide. */
export function TableauPrefactures({ prefactures, onValider }: Proprietes) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  return (
    <table>
      <caption>{t("plateforme.prefactures.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("plateforme.prefactures.colonne.tenant")}</th>
          <th scope="col">{t("plateforme.prefactures.colonne.detail")}</th>
          <th scope="col">{t("plateforme.prefactures.colonne.sousTotal")}</th>
          <th scope="col">{t("plateforme.prefactures.colonne.total")}</th>
          <th scope="col">{t("plateforme.prefactures.colonne.statut")}</th>
          <th scope="col">{t("plateforme.prefactures.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {prefactures.map((prefacture) => (
          <tr key={prefacture.id}>
            <td>{`${prefacture.nomLocataire} (${prefacture.codeLocataire})`}</td>
            <td><Detail prefacture={prefacture} /></td>
            <td>{montant(prefacture.sousTotal)}</td>
            <td>{montant(prefacture.total)}</td>
            <td>{prefacture.valideePar === null ? t("plateforme.prefactures.brouillon") : t("plateforme.prefactures.validee", { par: prefacture.valideePar })}</td>
            <td>{prefacture.valideePar === null && (
              <button type="button" onClick={() => { onValider(prefacture); }}
                aria-label={t("plateforme.prefactures.validerNommee", { nom: prefacture.nomLocataire })}>{t("plateforme.prefactures.valider")}</button>)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
