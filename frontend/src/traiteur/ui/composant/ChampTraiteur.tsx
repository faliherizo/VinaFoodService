import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly erreur: unknown;
  readonly type?: "text" | "number" | "date" | "time" | "email";
  /** Zone de texte sur plusieurs lignes plutôt qu'un champ d'une ligne. */
  readonly multiligne?: boolean;
  readonly aide?: string;
  readonly valeurInitiale?: string;
}

/**
 * Champ libellé du traiteur (date, heure, nombre, texte ou zone de texte) : l'erreur renvoyée par l'API pour ce chemin est affichée
 * sous le champ, reliée par `aria-describedby` et signalée par `aria-invalid` (WCAG 3.3.1).
 */
export function ChampTraiteur({ libelle, nom, erreur, type = "text", multiligne = false, aide, valeurInitiale }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  const attributs = { id, name: nom, defaultValue: valeurInitiale, "aria-invalid": code !== undefined,
    "aria-describedby": descriptions.length > 0 ? descriptions.join(" ") : undefined };
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      {multiligne ? <textarea {...attributs} /> : <input {...attributs} type={type} />}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
