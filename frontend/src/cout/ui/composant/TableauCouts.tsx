import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { CoutRecette, IntervalleCout } from "../../domaine/modele/Cout";
import { lignesSansCout } from "../../domaine/regle/montants";
import { Montant } from "./Montant";

interface Proprietes {
  readonly couts: readonly CoutRecette[];
  readonly onDetail: (cout: CoutRecette) => void;
}

function cleIntervalle(cout: CoutRecette): IntervalleCout | "PARTIEL" | "SANS_BORNES" {
  if (cout.estPartiel) return "PARTIEL";
  return cout.intervalle ?? "SANS_BORNES";
}

/** Ingrédients qui rendent le coût partiel, chacun lié à sa fiche denrée (on y corrige le prix ou la conversion). */
function PastillesSansCout({ cout }: { readonly cout: CoutRecette }) {
  const { t } = useTranslation();
  const lignes = lignesSansCout(cout);
  if (lignes.length === 0) return <>{t("cout.aucunIngredientSansCout")}</>;
  return (
    <ul className="pastilles-cout">
      {lignes.map((ligne) => (
        <li key={ligne.rang}>
          <Link className="pastille" to={`/approvisionnement/catalogue/${encodeURIComponent(ligne.denreeId)}`}>
            {t(`cout.cause.${ligne.cause}`, { denree: ligne.denree ?? t("cout.denreeInconnue") })}
          </Link>
        </li>
      ))}
    </ul>
  );
}

function LigneTableau({ cout, onDetail }: { readonly cout: CoutRecette; readonly onDetail: (cout: CoutRecette) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <th scope="row"><Link to={`/planification/recettes/${encodeURIComponent(cout.recetteId)}`}>{cout.nom}</Link></th>
      <td className="nombre" data-libelle={t("cout.colonne.cout")}><Montant valeur={cout.cout} devise={cout.devise} estMinimum={cout.estPartiel} /></td>
      <td className="nombre" data-libelle={t("cout.colonne.portions")}>{formaterNombre(cout.portions, i18n.language)}</td>
      <td className="nombre" data-libelle={t("cout.colonne.coutParPortion")}>
        <Montant valeur={cout.coutParPortion} devise={cout.devise} estMinimum={cout.estPartiel} />
      </td>
      <td data-libelle={t("cout.colonne.intervalle")}>{t(`cout.intervalle.${cleIntervalle(cout)}`)}</td>
      <td data-libelle={t("cout.colonne.sansCout")}><PastillesSansCout cout={cout} /></td>
      <td data-libelle={t("cout.colonne.actions")}>
        <button type="button" onClick={() => onDetail(cout)}>{t("cout.detail.action", { nom: cout.nom })}</button>
      </td>
    </tr>
  );
}

/**
 * Coût des recettes de la page. Sous 36 rem, chaque ligne devient une carte où chaque valeur est précédée de son libellé de
 * colonne : rien n'est masqué (1.4.10), les liens vers les fiches denrées restent atteignables.
 */
export function TableauCouts({ couts, onDetail }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-couts">
      <caption>{t("cout.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("cout.colonne.recette")}</th>
          <th scope="col" className="nombre">{t("cout.colonne.cout")}</th>
          <th scope="col" className="nombre">{t("cout.colonne.portions")}</th>
          <th scope="col" className="nombre">{t("cout.colonne.coutParPortion")}</th>
          <th scope="col">{t("cout.colonne.intervalle")}</th>
          <th scope="col">{t("cout.colonne.sansCout")}</th>
          <th scope="col">{t("cout.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>{couts.map((cout) => <LigneTableau key={cout.recetteId} cout={cout} onDetail={onDetail} />)}</tbody>
    </table>
  );
}
