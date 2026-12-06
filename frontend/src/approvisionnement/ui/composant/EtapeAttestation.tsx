import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { ActionReception } from "../../application/cas-utilisation/useReceptions";
import type { Reception } from "../../domaine/modele/Reception";
import { articlesConstates, articlesRetournes, estEnCours, estToutConstate } from "../../domaine/regle/receptions";

interface Proprietes {
  readonly reception: Reception;
  readonly peutRecevoir: boolean;
  readonly enCours: boolean;
  readonly onAgir: (action: ActionReception) => void;
}

/** Case « J'atteste… » exigée avant l'envoi ; son refus est annoncé sous la case et relié par `aria-describedby`. */
function FormulaireAttestation({ reception, enCours, onAgir }: Omit<Proprietes, "peutRecevoir">) {
  const { t } = useTranslation();
  const id = useId();
  const [atteste, setAtteste] = useState(false);
  const [refus, setRefus] = useState(false);
  const attester = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRefus(!atteste);
    if (atteste) onAgir({ nature: "attestation", version: reception.version });
  };
  return (
    <form onSubmit={attester} noValidate>
      <label className="case">
        <input type="checkbox" checked={atteste} aria-invalid={refus} aria-describedby={refus ? `${id}-erreur` : undefined}
          onChange={(evenement) => setAtteste(evenement.currentTarget.checked)} />
        {t("approvisionnement.reception.attestation.case")}
      </label>
      {refus && <p id={`${id}-erreur`} className="erreur-champ">
        {t("commun.erreur.approvisionnement.reception.attestation-requise")}</p>}
      <div className="actions">
        <button type="submit" className="principal" disabled={enCours}>{t("approvisionnement.reception.attestation.attester")}</button>
      </div>
    </form>
  );
}

/** Étape 4 : récapitulatif constaté / retourné, puis attestation (EF-42) ; une fois attestée, qui l'a faite et quand. */
export function EtapeAttestation({ reception, peutRecevoir, enCours, onAgir }: Proprietes) {
  const { t, i18n } = useTranslation();
  const attestee = reception.attestee;
  return (
    <>
      <p>{t("approvisionnement.reception.attestation.recapitulatif", { constates: articlesConstates(reception),
        total: reception.articles.length, retournes: articlesRetournes(reception).length })}</p>
      <p>{t("approvisionnement.reception.inventaire")}</p>
      {attestee !== null && <p>{t("approvisionnement.reception.attestation.attesteePar", { auteur: attestee.par,
        jour: formaterDateCivile(attestee.le.slice(0, 10), i18n.language) })}</p>}
      {estEnCours(reception) && !estToutConstate(reception) && <p>{t("approvisionnement.reception.attestation.aConstater")}</p>}
      {estEnCours(reception) && peutRecevoir && <FormulaireAttestation reception={reception} enCours={enCours} onAgir={onAgir} />}
    </>
  );
}
