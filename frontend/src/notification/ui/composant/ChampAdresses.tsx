import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly type: string;
  readonly adresses: readonly string[];
  readonly erreur: unknown;
}

/** Adresses d'un type, une par ligne ; l'erreur renvoyée pour ce type est reliée au champ (WCAG 3.3.1). */
export function ChampAdresses({ type, adresses, erreur }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(`destinataires.${type}`) : undefined;
  const descriptions = [`${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{t(`notification.type.${type}`)}</label>
      <p id={`${id}-aide`}>{t(`notification.aide.${type}`)}</p>
      <textarea id={id} name={type} rows={4} defaultValue={adresses.join("\n")} autoComplete="off" spellCheck={false}
        aria-invalid={code !== undefined} aria-describedby={descriptions} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
