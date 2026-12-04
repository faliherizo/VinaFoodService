import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { DenreeResume, References } from "../../domaine/modele/Denree";
import { libelleReference } from "../../domaine/regle/references";
import { TexteAllergenes } from "./TexteAllergenes";

interface Proprietes {
  readonly denrees: readonly DenreeResume[];
  readonly references: References;
}

/** Denrées de la page ; le nom mène à la fiche, une denrée retirée le dit en texte. */
export function TableauDenrees({ denrees, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <table className="tableau-denrees">
      <thead>
        <tr>
          <th scope="col">{t("catalogue.colonne.code")}</th>
          <th scope="col">{t("catalogue.colonne.denree")}</th>
          <th scope="col">{t("catalogue.colonne.categorie")}</th>
          <th scope="col">{t("catalogue.colonne.unite")}</th>
          <th scope="col">{t("catalogue.colonne.fournisseurs")}</th>
          <th scope="col">{t("catalogue.colonne.allergenes")}</th>
        </tr>
      </thead>
      <tbody>
        {denrees.map((denree) => (
          <tr key={denree.id}>
            <td>{denree.code}</td>
            <td>
              <Link to={`/approvisionnement/catalogue/${encodeURIComponent(denree.id)}`}>{denree.nom}</Link>
              {!denree.estActive && <span className="pastille">{t("catalogue.etat.retiree")}</span>}
            </td>
            <td>{libelleReference(references.categories, denree.categorieId, i18n.language)}</td>
            <td>{libelleReference(references.unites, denree.unitePrincipaleId, i18n.language)}</td>
            <td>{denree.nombreFournisseurs}</td>
            <td><TexteAllergenes allergenes={denree.allergenes} references={references.allergenes} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
