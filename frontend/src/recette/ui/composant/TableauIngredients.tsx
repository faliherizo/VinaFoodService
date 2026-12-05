import { useId, useRef } from "react";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Composante, IngredientVersion, References, Substitutions, VersionRecette } from "../../domaine/modele/Recette";
import { formaterFacteur } from "../../domaine/regle/formatage";
import { libelleReference } from "../../domaine/regle/references";
import { useQuantiteLisible } from "./useQuantiteLisible";

/** Choix des composantes de la lecture (EF-02). */
export interface ChoixComposantes {
  readonly substitutions: Substitutions;
  readonly onSubstituer: (rang: number, denreeId: string) => void;
  readonly onRevenir: () => void;
}

interface Proprietes {
  readonly version: VersionRecette;
  readonly references: References;
  readonly choix: ChoixComposantes;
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

interface ProprietesComposante {
  readonly ingredient: IngredientVersion;
  readonly references: References;
  readonly onSubstituer: (rang: number, denreeId: string) => void;
}

/**
 * Composante substituable (EF-02) : sa catégorie, puis une liste « la denrée prévue d'abord, ses substituts ensuite », chaque option
 * nommée par sa denrée et sa quantité de base ; le choix relit la version, la recette ne change pas.
 */
function ChoixComposante({ ingredient, references, onSubstituer }: ProprietesComposante) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const quantite = useQuantiteLisible(references.unites);
  const retenue = ingredient.composantes.find((composante) => composante.estRetenue)?.denreeId ?? ingredient.denreeId;
  const libelle = (composante: Composante) => t(composante.estPrevue ? "recette.ingredients.optionPrevue" : "recette.ingredients.optionSubstitut",
    { nom: composante.nom ?? t("recette.ingredients.denreeRetiree"), quantite: quantite(composante.quantite.valeur, composante.quantite.uniteId) });
  return (
    <div className="choix-composante">
      {ingredient.categorieId !== null && (
        <span className="detail-ligne">{t("recette.ingredients.categorie",
          { categorie: libelleReference(references.categories, ingredient.categorieId, i18n.language) })}</span>
      )}
      <label htmlFor={`${id}-choix`}>{t("recette.ingredients.choix", { rang: ingredient.rang })}</label>
      <select id={`${id}-choix`} value={retenue} onChange={(evenement) => { onSubstituer(ingredient.rang, evenement.target.value); }}>
        {ingredient.composantes.map((composante) => (
          <option key={composante.denreeId} value={composante.denreeId}>{libelle(composante)}</option>
        ))}
      </select>
    </div>
  );
}

interface ProprietesLigne {
  readonly ingredient: IngredientVersion;
  readonly references: References;
  readonly onSubstituer: (rang: number, denreeId: string) => void;
}

function LigneIngredient({ ingredient, references, onSubstituer }: ProprietesLigne) {
  const { t } = useTranslation();
  const quantite = useQuantiteLisible(references.unites);
  const enUnitePrincipale = useEnUnitePrincipale(references);
  const base = quantite(ingredient.quantite, ingredient.uniteId);
  const principale = enUnitePrincipale(ingredient);
  return (
    <>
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
      {ingredient.composantes.length > 0 && (
        <tr className="ligne-composante">
          <td colSpan={4}><ChoixComposante ingredient={ingredient} references={references} onSubstituer={onSubstituer} /></td>
        </tr>
      )}
    </>
  );
}

/**
 * Gabarit (EF-02) : pastille écrite, explication, et l'état de la variante lue annoncé (4.1.3) avec le retour à la recette prévue ;
 * ce retour retire sa commande, le focus passe donc au titre de la section (2.4.3).
 */
function EnteteGabarit({ choix, onRevenu }: { readonly choix: ChoixComposantes; readonly onRevenu: () => void }) {
  const { t } = useTranslation();
  const remplacees = Object.keys(choix.substitutions).length;
  return (
    <div className="entete-gabarit">
      <p><span className="pastille">{t("recette.ingredients.gabarit")}</span> {t("recette.ingredients.explicationGabarit")}</p>
      <p role="status">{remplacees > 0 ? t("recette.ingredients.variante", { count: remplacees }) : ""}</p>
      {remplacees > 0 && (
        <div className="actions">
          <button type="button" onClick={() => { choix.onRevenir(); onRevenu(); }}>{t("recette.ingredients.prevue")}</button>
        </div>
      )}
    </div>
  );
}

/**
 * Ingrédients mis à l'échelle (CA-14, CA-17) : la légende dit les portions et le facteur. À 390 px, deux colonnes (ingrédient,
 * quantité à produire) ; la quantité de base et l'unité principale passent dans une ligne secondaire. Un gabarit (EF-02) propose,
 * à chaque composante substituable, le choix de sa denrée.
 */
export function TableauIngredients({ version, references, choix }: Proprietes) {
  const { t, i18n } = useTranslation();
  const titre = useRef<HTMLHeadingElement>(null);
  return (
    <section aria-labelledby="titre-ingredients">
      <h2 id="titre-ingredients" ref={titre} tabIndex={-1}>{t("recette.ingredients.titre")}</h2>
      {version.estGabarit && <EnteteGabarit choix={choix} onRevenu={() => { titre.current?.focus(); }} />}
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
            {version.ingredients.map((ingredient) => (
              <LigneIngredient key={ingredient.rang} ingredient={ingredient} references={references} onSubstituer={choix.onSubstituer} />
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
