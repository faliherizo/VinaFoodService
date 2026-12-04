import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly erreur: unknown;
  /** Chemin d'erreur d'un groupe de champs (ex. `allergenes`, `nutriments`, `conversions`). */
  readonly champ: string;
}

/** Erreur que l'API rend pour un groupe de champs : affichée dans le groupe, dite en texte (WCAG 3.3.1). */
export function ErreurDeGroupe({ erreur, champ }: Proprietes) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
  return code === undefined ? null : <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>;
}
