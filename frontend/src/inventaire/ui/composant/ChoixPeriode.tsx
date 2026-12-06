import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { Periode } from "../../domaine/modele/Inventaire";

interface Proprietes {
  readonly periode: Periode;
  readonly onChanger: (periode: Periode) => void;
}

/** Période d'une lecture (mouvements, bilan) : deux dates civiles ; vides, les 30 derniers jours. */
export function ChoixPeriode({ periode, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <fieldset className="choix-periode">
      <legend>{t("inventaire.periode.legende")}</legend>
      <p id={`${id}-aide`}>{t("inventaire.periode.aide")}</p>
      <div className="champ">
        <label htmlFor={`${id}-du`}>{t("inventaire.periode.du")}</label>
        <input id={`${id}-du`} type="date" value={periode.du} aria-describedby={`${id}-aide`}
          onChange={(evenement) => onChanger({ ...periode, du: evenement.currentTarget.value })} />
      </div>
      <div className="champ">
        <label htmlFor={`${id}-au`}>{t("inventaire.periode.au")}</label>
        <input id={`${id}-au`} type="date" value={periode.au} aria-describedby={`${id}-aide`}
          onChange={(evenement) => onChanger({ ...periode, au: evenement.currentTarget.value })} />
      </div>
    </fieldset>
  );
}
