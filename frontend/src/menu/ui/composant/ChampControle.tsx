import { useId, type ReactNode } from "react";
import type { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

type Traduction = ReturnType<typeof useTranslation>["t"];

export interface ProprietesChamp {
  readonly libelle: string;
  /** Chemin de l'erreur renvoyée par l'API (ex. `variations[0].valeur`). */
  readonly chemin: string;
  readonly erreur: unknown;
  readonly t: Traduction;
  readonly aide?: string;
  readonly children: (id: string, description: string | undefined, invalide: boolean) => ReactNode;
}

/** Champ contrôlé libellé ; l'erreur de l'API pour son chemin est écrite dessous et reliée (WCAG 3.3.1). */
export function ChampControle({ libelle, chemin, erreur, t, aide, children }: ProprietesChamp) {
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(chemin) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      {children(id, descriptions.length > 0 ? descriptions.join(" ") : undefined, code !== undefined)}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
