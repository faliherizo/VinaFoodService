import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useDenreesProposees } from "../../application/cas-utilisation/useRecette";
import type { LigneIngredient, LigneSubstitut, Reference } from "../../domaine/modele/Recette";
import {
  choisirDenree, deplacer, ligneIngredientVide, ligneSubstitutVide, remplacer, retirer, type FabriqueCle,
} from "../../domaine/regle/lignesBrouillon";
import { optionsParmi } from "../../domaine/regle/references";
import { SUBSTITUTS_MAX } from "../../domaine/regle/substitutions";
import { BoutonsLigne } from "./BoutonsLigne";
import { ChoixDenree } from "./ChoixDenree";
import { ListeErreursGroupe } from "./ListeErreursGroupe";

/**
 * Unités admises d'une ligne : celles de la denrée choisie ; pour une ligne reprise de la version lue, celles que le catalogue
 * propose pour sa denrée (cherchée par son code), et d'ici là l'unité saisie.
 */
function useUnitesAdmises(ligne: LigneSubstitut): readonly string[] {
  const proposees = useDenreesProposees(ligne.unites === null && ligne.denree !== null ? ligne.denree.code : "");
  if (ligne.unites !== null) return ligne.unites;
  const trouvee = proposees.data?.find((denree) => denree.id === ligne.denree?.id);
  return trouvee?.unites ?? (ligne.uniteId === "" ? [] : [ligne.uniteId]);
}

interface ProprietesQuantite {
  readonly ligne: LigneSubstitut;
  readonly unites: readonly Reference[];
  readonly onChanger: (ligne: LigneSubstitut) => void;
}

/** Quantité et unité d'une ligne (ingrédient ou substitut) : seules les unités que la denrée sait convertir sont proposées. */
function ChampsQuantite({ ligne, unites, onChanger }: ProprietesQuantite) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const admises = useUnitesAdmises(ligne);
  return (
    <>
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
    </>
  );
}

interface ProprietesSubstituts {
  readonly ingredient: LigneIngredient;
  readonly rang: number;
  readonly unites: readonly Reference[];
  readonly cle: FabriqueCle;
  readonly onChanger: (substituts: readonly LigneSubstitut[]) => void;
}

/** Substituts d'un ingrédient (EF-02) : chacun sa denrée, sa quantité et son unité ; aucun substitut : une denrée fixe. */
function SaisieSubstituts({ ingredient, rang, unites, cle, onChanger }: ProprietesSubstituts) {
  const { t } = useTranslation();
  const id = useId();
  const substituts = ingredient.substituts;
  return (
    <fieldset className="champ-formulaire saisie-substituts" aria-describedby={`${id}-aide`}>
      <legend>{t("recette.brouillon.substitut.legende", { rang })}</legend>
      <p id={`${id}-aide`}>{t("recette.brouillon.substitut.aide")}</p>
      {substituts.length === 0 && <p>{t("recette.brouillon.substitut.aucun")}</p>}
      {substituts.map((substitut, position) => {
        const numero = position + 1;
        return (
          <div key={substitut.cle} className="ligne-substitut" role="group" aria-label={t("recette.brouillon.substitut.titre", { numero })}>
            <ChoixDenree rang={rang} denree={substitut.denree} nom={t("recette.brouillon.substitut.nomChoisir", { numero, rang })}
              onChoisir={(denree) => { onChanger(remplacer(substituts, position, choisirDenree(substitut, denree))); }} />
            <div className="champs-ligne">
              <ChampsQuantite ligne={substitut} unites={unites}
                onChanger={(modifie) => { onChanger(remplacer(substituts, position, modifie)); }} />
            </div>
            <BoutonsLigne rang={position} nombre={substituts.length} onRetirer={() => { onChanger(retirer(substituts, position)); }}
              noms={{ retirer: t("recette.brouillon.substitut.nomRetirer", { numero, rang }) }} />
          </div>
        );
      })}
      {substituts.length < SUBSTITUTS_MAX && (
        <div className="actions">
          <button type="button" aria-label={t("recette.brouillon.substitut.nomAjouter", { rang })}
            onClick={() => { onChanger([...substituts, ligneSubstitutVide(cle())]); }}>
            {t("recette.brouillon.substitut.ajouter")}
          </button>
        </div>
      )}
    </fieldset>
  );
}

interface ProprietesLigne {
  readonly ligne: LigneIngredient;
  readonly rang: number;
  readonly nombre: number;
  readonly unites: readonly Reference[];
  readonly cle: FabriqueCle;
  readonly onChanger: (ligne: LigneIngredient) => void;
  readonly onDeplacer: (decalage: -1 | 1) => void;
  readonly onRetirer: () => void;
}

function LigneSaisie({ ligne, rang, nombre, unites, cle, onChanger, onDeplacer, onRetirer }: ProprietesLigne) {
  const { t } = useTranslation();
  const id = useId();
  const numero = rang + 1;
  return (
    <fieldset className="champ-formulaire ligne-saisie">
      <legend>{t("recette.brouillon.ingredient.legende", { rang: numero })}</legend>
      <ChoixDenree rang={numero} denree={ligne.denree} onChoisir={(denree) => { onChanger(choisirDenree(ligne, denree)); }} />
      <div className="champs-ligne">
        <ChampsQuantite ligne={ligne} unites={unites} onChanger={(modifiee) => { onChanger({ ...ligne, ...modifiee }); }} />
        <div className="champ">
          <label htmlFor={`${id}-precision`}>{t("recette.brouillon.ingredient.precision")}</label>
          <input id={`${id}-precision`} value={ligne.precision}
            onChange={(evenement) => { onChanger({ ...ligne, precision: evenement.target.value }); }} />
        </div>
      </div>
      <SaisieSubstituts ingredient={ligne} rang={numero} unites={unites} cle={cle}
        onChanger={(substituts) => { onChanger({ ...ligne, substituts }); }} />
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

/**
 * Ingrédients du brouillon (CA-8) : lignes ajoutées, retirées, réordonnées, chacune avec ses substituts (EF-02) ; erreurs de la liste
 * annoncées dans la section.
 */
export function SaisieIngredients({ lignes, unites, erreur, cle, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("recette.brouillon.section.ingredients")}</h2>
      <ListeErreursGroupe erreur={erreur} champ="ingredients" id={`${id}-erreurs`} />
      {lignes.length === 0 && <p>{t("recette.brouillon.ingredient.aucun")}</p>}
      {lignes.map((ligne, rang) => (
        <LigneSaisie key={ligne.cle} ligne={ligne} rang={rang} nombre={lignes.length} unites={unites} cle={cle}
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
