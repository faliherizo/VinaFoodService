import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { Locataire } from "../../domaine/modele/Locataire";

/** Registre des tenants : code (lien vers la fiche), nom, statut, motif de suspension. */
export function TableauLocataires({ locataires }: { readonly locataires: readonly Locataire[] }) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("plateforme.registre.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("plateforme.champs.code")}</th>
          <th scope="col">{t("plateforme.champs.nom")}</th>
          <th scope="col">{t("plateforme.champs.statut")}</th>
          <th scope="col">{t("plateforme.champs.motifSuspension")}</th>
        </tr>
      </thead>
      <tbody>
        {locataires.map((locataire) => (
          <tr key={locataire.id}>
            <th scope="row"><Link to={`/plateforme/locataires/${locataire.id}`}>{locataire.code}</Link></th>
            <td>{locataire.nom}</td>
            <td>{t(`plateforme.statuts.${locataire.statut}`)}</td>
            <td>{locataire.motifSuspension ?? "—"}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
