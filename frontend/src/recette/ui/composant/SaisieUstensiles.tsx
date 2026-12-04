import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { LigneUstensile, Reference } from "../../domaine/modele/Recette";
import { ligneUstensileVide, remplacer, retirer, type FabriqueCle } from "../../domaine/regle/lignesBrouillon";
import { optionsReferences } from "../../domaine/regle/references";
import { BoutonsLigne } from "./BoutonsLigne";
import { ListeErreursGroupe } from "./ListeErreursGroupe";

interface ProprietesLigne {
  readonly ligne: LigneUstensile;
  readonly rang: number;
  readonly ustensiles: readonly Reference[];
  readonly onChanger: (ligne: LigneUstensile) => void;
  readonly onRetirer: () => void;
}

function LigneSaisie({ ligne, rang, ustensiles, onChanger, onRetirer }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <fieldset className="champ-formulaire ligne-saisie">
      <legend>{t("recette.brouillon.ustensile.legende", { rang: rang + 1 })}</legend>
      <div className="champs-ligne">
        <div className="champ">
          <label htmlFor={`${id}-ustensile`}>{t("recette.brouillon.ustensile.ustensile")}</label>
          <select id={`${id}-ustensile`} value={ligne.ustensileId}
            onChange={(evenement) => { onChanger({ ...ligne, ustensileId: evenement.target.value }); }}>
            <option value="">{t("recette.brouillon.choisir")}</option>
            {optionsReferences(ustensiles, i18n.language, [ligne.ustensileId])
              .map((option) => <option key={option.valeur} value={option.valeur}>{option.libelle}</option>)}
          </select>
        </div>
        <div className="champ">
          <label htmlFor={`${id}-nombre`}>{t("recette.brouillon.ustensile.nombre")}</label>
          <input id={`${id}-nombre`} inputMode="numeric" value={ligne.nombre}
            onChange={(evenement) => { onChanger({ ...ligne, nombre: evenement.target.value }); }} />
        </div>
      </div>
      <BoutonsLigne rang={rang} nombre={1} onRetirer={onRetirer} noms={{ retirer: t("recette.brouillon.ustensile.nomRetirer", { rang: rang + 1 }) }} />
    </fieldset>
  );
}

interface Proprietes {
  readonly lignes: readonly LigneUstensile[];
  readonly ustensiles: readonly Reference[];
  readonly erreur: unknown;
  readonly cle: FabriqueCle;
  readonly onChanger: (lignes: readonly LigneUstensile[]) => void;
}

/** Ustensiles de service qui mesurent la portion (CA-9, EF-06) : un ustensile en vigueur et un nombre par portion. */
export function SaisieUstensiles({ lignes, ustensiles, erreur, cle, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("recette.brouillon.section.ustensiles")}</h2>
      <ListeErreursGroupe erreur={erreur} champ="ustensiles" id={`${id}-erreurs`} />
      {lignes.length === 0 && <p>{t("recette.brouillon.ustensile.aucun")}</p>}
      {lignes.map((ligne, rang) => (
        <LigneSaisie key={ligne.cle} ligne={ligne} rang={rang} ustensiles={ustensiles}
          onChanger={(modifiee) => { onChanger(remplacer(lignes, rang, modifiee)); }} onRetirer={() => { onChanger(retirer(lignes, rang)); }} />
      ))}
      <div className="actions">
        <button type="button" onClick={() => { onChanger([...lignes, ligneUstensileVide(cle())]); }}>{t("recette.brouillon.ustensile.ajouter")}</button>
      </div>
    </section>
  );
}
