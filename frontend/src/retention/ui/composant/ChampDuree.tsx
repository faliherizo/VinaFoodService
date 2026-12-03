import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  /** Chemin du champ, tel que l'API le désigne dans ses erreurs (ex. « durees.NOTIFICATIONS »). */
  readonly nom: string;
  readonly libelle: string;
  readonly aide: string;
  readonly jours: number | undefined;
  readonly erreur: unknown;
}

/** Durée en jours avec ses bornes ; vide = aucune durée. Erreur reliée au champ (WCAG 3.3.1). */
export function ChampDuree({ nom, libelle, aide, jours, erreur }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [`${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <p id={`${id}-aide`}>{aide}</p>
      <input id={id} name={nom} type="text" inputMode="numeric" defaultValue={jours === undefined ? "" : String(jours)}
        aria-invalid={code !== undefined} aria-describedby={descriptions} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
