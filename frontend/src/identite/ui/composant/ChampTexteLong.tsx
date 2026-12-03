import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly erreur: unknown;
  readonly aide: string;
  readonly valeurInitiale: string;
}

/**
 * Texte de plusieurs lignes (certificat PEM) : aide et erreur renvoyée par l'API pour ce chemin liées par `aria-describedby`, champ
 * signalé par `aria-invalid` (WCAG 3.3.1) ; aucune correction automatique n'altère le contenu collé.
 */
export function ChampTexteLong({ libelle, nom, erreur, aide, valeurInitiale }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [`${id}-aide`, ...(code === undefined ? [] : [`${id}-erreur`])].join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <p id={`${id}-aide`}>{aide}</p>
      <textarea id={id} name={nom} rows={6} defaultValue={valeurInitiale} spellCheck={false} autoCorrect="off" autoCapitalize="none"
        className="texte-pem" aria-invalid={code !== undefined} aria-describedby={descriptions} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
