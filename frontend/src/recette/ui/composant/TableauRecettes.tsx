import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { RecetteResume, References } from "../../domaine/modele/Recette";
import { libelleReference } from "../../domaine/regle/references";
import { TexteAllergenes } from "./TexteAllergenes";

interface Proprietes {
  readonly recettes: readonly RecetteResume[];
  readonly references: References;
}

/** Version active « v2 », ou un tiret doublé d'un texte réservé aux technologies d'assistance. */
function VersionActive({ numero }: { readonly numero: number | null }) {
  const { t } = useTranslation();
  if (numero !== null) return <>{t("recette.versionCourte", { numero })}</>;
  return (
    <>
      <span aria-hidden="true">—</span>
      <span className="visuellement-masque">{t("recette.aucuneVersion")}</span>
    </>
  );
}

/** État écrit dans une pastille : « Active », « v3 proposée » ou « Brouillon » ; l'unicité se lit sans la couleur (CA-11). */
function EtatRecette({ recette }: { readonly recette: RecetteResume }) {
  const { t } = useTranslation();
  return <span className="pastille pastille-recette">{t(`recette.etat.${recette.etat}`, { numero: recette.versionBrouillon })}</span>;
}

/** Recettes de la page : le mets mène à sa fiche ; à 390 px, chaque rangée s'empile avec le libellé de chaque colonne. */
export function TableauRecettes({ recettes, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const colonnes = { mets: t("recette.colonne.mets"), version: t("recette.colonne.version"), typePlat: t("recette.colonne.typePlat"),
    portions: t("recette.colonne.portions"), allergenes: t("recette.colonne.allergenes"), etat: t("recette.colonne.etat") };
  return (
    <table className="tableau-empile tableau-recettes">
      <thead>
        <tr>{Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {recettes.map((recette) => (
          <tr key={recette.id}>
            <td data-libelle={colonnes.mets}><Link to={`/planification/recettes/${encodeURIComponent(recette.id)}`}>{recette.nom}</Link></td>
            <td data-libelle={colonnes.version}><VersionActive numero={recette.versionActive} /></td>
            <td data-libelle={colonnes.typePlat}>{libelleReference(references.typesPlat, recette.typePlatId, i18n.language)}</td>
            <td data-libelle={colonnes.portions}>{formaterNombre(recette.portionsBase, i18n.language)}</td>
            <td data-libelle={colonnes.allergenes}><TexteAllergenes allergenes={recette.allergenes} references={references.allergenes} /></td>
            <td data-libelle={colonnes.etat}><EtatRecette recette={recette} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
