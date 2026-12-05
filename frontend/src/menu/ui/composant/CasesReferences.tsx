import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { ReferenceMenu } from "../../domaine/modele/Composition";
import { libelleDe } from "../../domaine/regle/composition";

interface Proprietes {
  readonly legende: string;
  readonly aide?: string;
  /** Nom des cases et chemin de l'erreur renvoyée par l'API (ex. `parametres.familles`). */
  readonly nom: string;
  readonly references: readonly ReferenceMenu[];
  readonly choisies: readonly string[];
  readonly erreur: unknown;
}

/**
 * Cases à cocher d'un référentiel du tenant (cibles de 44 px) : les valeurs en vigueur, et celles déjà choisies qui ne le sont plus
 * (pour pouvoir les retirer) ; l'erreur du champ est écrite sous la légende et reliée au groupe.
 */
export function CasesReferences({ legende, aide, nom, references, choisies, erreur }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const proposees = references.filter((reference) => reference.estEnVigueur || choisies.includes(reference.id));
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <fieldset aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined}>
      <legend>{legende}</legend>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {proposees.length === 0 ? <p>{t("menu.regles.aucuneValeur")}</p> : proposees.map((reference) => (
        <label key={reference.id} className="case">
          <input type="checkbox" name={nom} value={reference.id} defaultChecked={choisies.includes(reference.id)} />
          {libelleDe(references, reference.id, i18n.language)}
        </label>
      ))}
    </fieldset>
  );
}
