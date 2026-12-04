import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly erreur: unknown;
  readonly aide: string;
  readonly valeurInitiale?: string;
}

/** Zone de texte libellée ; l'erreur de l'API pour ce chemin est affichée dessous et reliée (`aria-describedby`, 3.3.1). */
export function ChampTexteLong({ libelle, nom, erreur, aide, valeurInitiale }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`;
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <p id={`${id}-aide`}>{aide}</p>
      <textarea id={id} name={nom} defaultValue={valeurInitiale} aria-invalid={code !== undefined}
        aria-describedby={descriptions} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
