import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly erreur: unknown;
  readonly type?: "text" | "number" | "date" | "datetime-local";
  readonly aide?: string;
  /** Valeur à l'ouverture (ex. la valeur enregistrée, lors d'une correction). */
  readonly valeurInitiale?: string;
}

/** Valeur texte d'un champ soumis (un fichier n'est jamais attendu). */
export function valeurDuChamp(formulaire: FormData, nom: string): string {
  const valeur = formulaire.get(nom);
  return typeof valeur === "string" ? valeur : "";
}

/**
 * Champ libellé dont l'erreur renvoyée par l'API pour ce chemin est affichée sous le champ, reliée par
 * `aria-describedby` et signalée par `aria-invalid` (WCAG 3.3.1) : le message dit quoi corriger.
 */
export function ChampFormulaire({ libelle, nom, erreur, type = "text", aide, valeurInitiale }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <input id={id} name={nom} type={type} defaultValue={valeurInitiale} aria-invalid={code !== undefined}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
