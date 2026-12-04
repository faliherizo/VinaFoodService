import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../domaine/erreur/ErreursApi";

export interface OptionSelection {
  readonly valeur: string;
  readonly libelle: string;
}

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly options: readonly OptionSelection[];
  readonly erreur: unknown;
  /** Libellé de l'option vide (valeur ""), proposée en premier quand le choix est facultatif. */
  readonly optionVide?: string;
  /** Valeur sélectionnée à l'ouverture (ex. le choix actuellement enregistré). */
  readonly valeurInitiale?: string;
  readonly aide?: string;
}

/** Liste native libellée ; l'erreur renvoyée par l'API pour ce chemin est affichée et reliée comme pour un champ texte. */
export function ChampSelection({ libelle, nom, options, erreur, optionVide, valeurInitiale, aide }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <select id={id} name={nom} defaultValue={valeurInitiale} aria-invalid={code !== undefined}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined}>
        {optionVide !== undefined && <option value="">{optionVide}</option>}
        {options.map((option) => <option key={option.valeur} value={option.valeur}>{option.libelle}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
