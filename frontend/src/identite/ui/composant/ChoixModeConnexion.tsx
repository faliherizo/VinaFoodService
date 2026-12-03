import { useTranslation } from "react-i18next";
import type { ModeConnexion } from "../../domaine/modele/SecondFacteur";

interface Proprietes {
  readonly mode: ModeConnexion;
  readonly onChoisir: (mode: ModeConnexion) => void;
}

const MODES: readonly ModeConnexion[] = ["annuaire", "locale"];

/** Choix du compte quand l'organisation offre les deux modes (VM-06, CA-1) : boutons radio natifs groupés sous leur légende. */
export function ChoixModeConnexion({ mode, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  return (
    <fieldset className="champ-formulaire">
      <legend>{t("connexion.mode.legende")}</legend>
      {MODES.map((candidat) => (
        <label key={candidat} className="case">
          <input type="radio" name="mode" value={candidat} checked={mode === candidat} onChange={() => { onChoisir(candidat); }} />
          {t(`connexion.mode.${candidat}`)}
        </label>
      ))}
    </fieldset>
  );
}
