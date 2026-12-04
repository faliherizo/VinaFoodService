import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { IngredientVersion, References, VersionRecette } from "../../domaine/modele/Recette";
import { formaterFacteur } from "../../domaine/regle/formatage";
import { useQuantiteLisible } from "./useQuantiteLisible";

interface Proprietes {
  readonly version: VersionRecette;
  readonly references: References;
}

/** Équivalent en unité principale, ou la conversion disparue depuis la saisie, signalée et jamais supposée (CA-14). */
function useEnUnitePrincipale(references: References): (ingredient: IngredientVersion) => string {
  const { t } = useTranslation();
  const quantite = useQuantiteLisible(references.unites);
  return (ingredient) => {
    if (ingredient.enUnitePrincipale !== null) return quantite(ingredient.enUnitePrincipale.valeur, ingredient.enUnitePrincipale.uniteId);
    return ingredient.conversionAbsente ? t("recette.ingredients.conversionAbsente") : t("recette.nonPrecise");
  };
}

function LigneIngredient({ ingredient, references }: { readonly ingredient: IngredientVersion; readonly references: References }) {
  const { t } = useTranslation();
  const quantite = useQuantiteLisible(references.unites);
  const enUnitePrincipale = useEnUnitePrincipale(references);
  const base = quantite(ingredient.quantite, ingredient.uniteId);
  const principale = enUnitePrincipale(ingredient);
  return (
    <tr>
      <th scope="row">
        {ingredient.nom}
        {ingredient.precision !== null && <span className="detail-ligne">{ingredient.precision}</span>}
        <span className="detail-ligne detail-etroit">{t("recette.ingredients.secondaire", { base, principale })}</span>
      </th>
      <td className="colonne-large">{base}</td>
      <td>{quantite(ingredient.quantiteAProduire, ingredient.uniteId)}</td>
      <td className="colonne-large">{principale}</td>
    </tr>
  );
}

/**
 * Ingrédients mis à l'échelle (CA-14, CA-17) : la légende dit les portions et le facteur. À 390 px, deux colonnes (ingrédient,
 * quantité à produire) ; la quantité de base et l'unité principale passent dans une ligne secondaire.
 */
export function TableauIngredients({ version, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <section aria-labelledby="titre-ingredients">
      <h2 id="titre-ingredients">{t("recette.ingredients.titre")}</h2>
      {version.ingredients.length === 0 ? <p>{t("recette.ingredients.aucun")}</p> : (
        <table className="tableau-ingredients">
          <caption>{t("recette.ingredients.legende", { portions: formaterNombre(version.echelle.portions, i18n.language),
            facteur: formaterFacteur(version.echelle.facteur, i18n.language) })}</caption>
          <thead>
            <tr>
              <th scope="col">{t("recette.ingredients.colonne.ingredient")}</th>
              <th scope="col" className="colonne-large">{t("recette.ingredients.colonne.base")}</th>
              <th scope="col">{t("recette.ingredients.colonne.aProduire")}</th>
              <th scope="col" className="colonne-large">{t("recette.ingredients.colonne.principale")}</th>
            </tr>
          </thead>
          <tbody>
            {version.ingredients.map((ingredient) => <LigneIngredient key={ingredient.rang} ingredient={ingredient} references={references} />)}
          </tbody>
        </table>
      )}
    </section>
  );
}
