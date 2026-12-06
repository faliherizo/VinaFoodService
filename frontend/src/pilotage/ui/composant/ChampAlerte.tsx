import { useId } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface Proprietes {
  readonly libelle: string;
  /** Chemin du champ dans la demande, tel que le serveur le nomme dans ses erreurs (`reglages[1].seuil`). */
  readonly nom: string;
  readonly valeur: string;
  readonly aide?: string;
  readonly erreur: unknown;
  readonly formats: FormatsAlertes;
  readonly onChanger: (valeur: string) => void;
}

/** Nombre saisi au clavier décimal ; l'erreur du serveur pour ce chemin est affichée et reliée au champ. */
export function ChampAlerte({ libelle, nom, valeur, aide, erreur, formats, onChanger }: Proprietes) {
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <input id={id} name={nom} inputMode="decimal" value={valeur} aria-invalid={code !== undefined}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined}
        onChange={(evenement) => { onChanger(evenement.currentTarget.value); }} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{formats.t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
