import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useDenreesProposees } from "../../application/cas-utilisation/useRecette";
import type { LigneIngredient, Reference } from "../../domaine/modele/Recette";
import { choisirDenree, deplacer, ligneIngredientVide, remplacer, retirer, type FabriqueCle } from "../../domaine/regle/lignesBrouillon";
import { optionsParmi } from "../../domaine/regle/references";
import { BoutonsLigne } from "./BoutonsLigne";
import { ChoixDenree } from "./ChoixDenree";
import { ListeErreursGroupe } from "./ListeErreursGroupe";

/**
 * Unités admises d'une ligne : celles de la denrée choisie ; pour une ligne reprise de la version lue, celles que le catalogue
 * propose pour sa denrée (cherchée par son code), et d'ici là l'unité saisie.
 */
function useUnitesAdmises(ligne: LigneIngredient): readonly string[] {
  const proposees = useDenreesProposees(ligne.unites === null && ligne.denree !== null ? ligne.denree.code : "");
  if (ligne.unites !== null) return ligne.unites;
  const trouvee = proposees.data?.find((denree) => denree.id === ligne.denree?.id);
  return trouvee?.unites ?? (ligne.uniteId === "" ? [] : [ligne.uniteId]);
}

interface ProprietesLigne {
  readonly ligne: LigneIngredient;
  readonly rang: number;
  readonly nombre: number;
  readonly unites: readonly Reference[];
  readonly onChanger: (ligne: LigneIngredient) => void;
  readonly onDeplacer: (decalage: -1 | 1) => void;
  readonly onRetirer: () => void;
}

function LigneSaisie({ ligne, rang, nombre, unites, onChanger, onDeplacer, onRetirer }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const numero = rang + 1;
  const admises = useUnitesAdmises(ligne);
  return (
    <fieldset className="champ-formulaire ligne-saisie">
      <legend>{t("recette.brouillon.ingredient.legende", { rang: numero })}</legend>
      <ChoixDenree rang={numero} denree={ligne.denree} onChoisir={(denree) => { onChanger(choisirDenree(ligne, denree)); }} />
      <div className="champs-ligne">
        <div className="champ">
          <label htmlFor={`${id}-quantite`}>{t("recette.brouillon.ingredient.quantite")}</label>
          <input id={`${id}-quantite`} inputMode="decimal" value={ligne.quantite}
            onChange={(evenement) => { onChanger({ ...ligne, quantite: evenement.target.value }); }} />
        </div>
        <div className="champ">
          <label htmlFor={`${id}-unite`}>{t("recette.brouillon.ingredient.unite")}</label>
          <select id={`${id}-unite`} value={ligne.uniteId} onChange={(evenement) => { onChanger({ ...ligne, uniteId: evenement.target.value }); }}>
            <option value="">{t("recette.brouillon.choisir")}</option>
            {optionsParmi(unites, admises, i18n.language).map((option) => <option key={option.valeur} value={option.valeur}>{option.libelle}</option>)}
          </select>
        </div>
        <div className="champ">
          <label htmlFor={`${id}-precision`}>{t("recette.brouillon.ingredient.precision")}</label>
          <input id={`${id}-precision`} value={ligne.precision}
            onChange={(evenement) => { onChanger({ ...ligne, precision: evenement.target.value }); }} />
        </div>
      </div>
      <BoutonsLigne rang={rang} nombre={nombre} onDeplacer={onDeplacer} onRetirer={onRetirer}
        noms={{ monter: t("recette.brouillon.ingredient.nomMonter", { rang: numero }),
          descendre: t("recette.brouillon.ingredient.nomDescendre", { rang: numero }),
          retirer: t("recette.brouillon.ingredient.nomRetirer", { rang: numero }) }} />
    </fieldset>
  );
}

interface Proprietes {
  readonly lignes: readonly LigneIngredient[];
  readonly unites: readonly Reference[];
  readonly erreur: unknown;
  readonly cle: FabriqueCle;
  readonly onChanger: (lignes: readonly LigneIngredient[]) => void;
}

/** Ingrédients du brouillon (CA-8) : lignes ajoutées, retirées, réordonnées ; erreurs de la liste annoncées dans la section. */
export function SaisieIngredients({ lignes, unites, erreur, cle, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("recette.brouillon.section.ingredients")}</h2>
      <ListeErreursGroupe erreur={erreur} champ="ingredients" id={`${id}-erreurs`} />
      {lignes.length === 0 && <p>{t("recette.brouillon.ingredient.aucun")}</p>}
      {lignes.map((ligne, rang) => (
        <LigneSaisie key={ligne.cle} ligne={ligne} rang={rang} nombre={lignes.length} unites={unites}
          onChanger={(modifiee) => { onChanger(remplacer(lignes, rang, modifiee)); }}
          onDeplacer={(decalage) => { onChanger(deplacer(lignes, rang, decalage)); }}
          onRetirer={() => { onChanger(retirer(lignes, rang)); }} />
      ))}
      <div className="actions">
        <button type="button" onClick={() => { onChanger([...lignes, ligneIngredientVide(cle())]); }}>
          {t("recette.brouillon.ingredient.ajouter")}
        </button>
      </div>
    </section>
  );
}
