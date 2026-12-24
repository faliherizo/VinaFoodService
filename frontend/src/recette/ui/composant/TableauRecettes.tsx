import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { RecetteResume, References } from "../../domaine/modele/Recette";
import { libelleReference } from "../../domaine/regle/references";
import { CoutPortionBottin, IntervalleBottin, type CoutsPage } from "./CellulesCout";
import { TexteAllergenes } from "./TexteAllergenes";

interface Proprietes {
  readonly recettes: readonly RecetteResume[];
  readonly references: References;
  /** Coûts au site choisi (VF-88) ; `null` : sans site ou sans `cout.lire`, aucune colonne de coût. */
  readonly couts: CoutsPage | null;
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

/** Fiche de la recette ; le site des coûts la suit. */
function lienFiche(recette: RecetteResume, couts: CoutsPage | null): string {
  const chemin = `/planification/recettes/${encodeURIComponent(recette.id)}`;
  return couts === null ? chemin : `${chemin}?${new URLSearchParams({ site: couts.siteId }).toString()}`;
}

/** Colonnes du coût (VF-88) : coût par portion et intervalle au site choisi. */
function CellulesCoutRecette({ recette, couts, colonnes }: { readonly recette: RecetteResume; readonly couts: CoutsPage;
  readonly colonnes: Readonly<Record<"cout" | "intervalle", string>> }) {
  const cout = couts.parRecette?.get(recette.id);
  return (
    <>
      <td className="nombre" data-libelle={colonnes.cout}><CoutPortionBottin cout={cout} page={couts} /></td>
      <td data-libelle={colonnes.intervalle}>{!couts.enCours && <IntervalleBottin cout={cout} estGabarit={recette.estGabarit} />}</td>
    </>
  );
}

/** Recettes de la page : le mets mène à sa fiche ; à 390 px, chaque rangée s'empile avec le libellé de chaque colonne. */
export function TableauRecettes({ recettes, references, couts }: Proprietes) {
  const { t, i18n } = useTranslation();
  const colonnes = { mets: t("recette.colonne.mets"), version: t("recette.colonne.version"), typePlat: t("recette.colonne.typePlat"),
    portions: t("recette.colonne.portions"), cout: t("recette.colonne.coutPortion"), intervalle: t("recette.colonne.intervalle"),
    allergenes: t("recette.colonne.allergenes"), etat: t("recette.colonne.etat") };
  const entetes = Object.entries(colonnes).filter(([cle]) => couts !== null || (cle !== "cout" && cle !== "intervalle"));
  return (
    <table className="tableau-empile tableau-recettes">
      <thead>
        <tr>{entetes.map(([cle, libelle]) => <th key={cle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {recettes.map((recette) => (
          <tr key={recette.id}>
            <td data-libelle={colonnes.mets}><Link to={lienFiche(recette, couts)}>{recette.nom}</Link></td>
            <td data-libelle={colonnes.version}><VersionActive numero={recette.versionActive} /></td>
            <td data-libelle={colonnes.typePlat}>{libelleReference(references.typesPlat, recette.typePlatId, i18n.language)}</td>
            <td data-libelle={colonnes.portions}>{formaterNombre(recette.portionsBase, i18n.language)}</td>
            {couts !== null && <CellulesCoutRecette recette={recette} couts={couts} colonnes={colonnes} />}
            <td data-libelle={colonnes.allergenes}><TexteAllergenes allergenes={recette.allergenes} references={references.allergenes} /></td>
            <td data-libelle={colonnes.etat}><EtatRecette recette={recette} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
