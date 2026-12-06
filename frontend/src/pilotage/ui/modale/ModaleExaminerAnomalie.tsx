import { useId, useState, type SyntheticEvent } from "react";
import { Link } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTraiterAnomalie } from "../../application/cas-utilisation/useAnomalies";
import type { Anomalie, DecisionAnomalie } from "../../domaine/modele/Anomalie";
import { cheminCorrection, cheminHistorique, DECISIONS_ANOMALIE, exigeMotif, MOTIF_MAX } from "../../domaine/regle/anomalies";
import type { FormatsAnomalies } from "../composant/useFormatsAnomalies";

interface Proprietes {
  readonly anomalie: Anomalie;
  readonly formats: FormatsAnomalies;
  readonly onFermer: () => void;
}

/** Facteurs publiés (ADR 0104) et analyses que l'anomalie peut fausser. */
function Explication({ anomalie, formats }: Omit<Proprietes, "onFermer">) {
  const { t } = formats;
  return (
    <>
      <h3>{t("pilotage.anomalies.facteurs")}</h3>
      <dl className="facteurs-indicateur">
        {anomalie.facteurs.map((facteur) => (
          <div key={facteur.code}>
            <dt>{t(`pilotage.alertes.facteur.${facteur.code}`, { defaultValue: facteur.code })}</dt>
            <dd>{formats.facteur(facteur)}</dd>
          </div>
        ))}
      </dl>
      {anomalie.faussees.length > 0 && (
        <>
          <h3>{t("pilotage.anomalies.faussees")}</h3>
          <ul>{anomalie.faussees.map((analyse) => <li key={analyse}>{t(`pilotage.anomalies.analyse.${analyse}`, { defaultValue: analyse })}</li>)}</ul>
        </>
      )}
    </>
  );
}

/** Décision ajoutée au registre : prise en charge ; justifiée ou exclue des calculs, avec motif. */
function FormulaireDecision({ anomalie, formats, onFermer }: Proprietes) {
  const { t } = formats;
  const id = useId();
  const traitement = useTraiterAnomalie();
  const [decision, setDecision] = useState<DecisionAnomalie>("PRISE_EN_CHARGE");
  const code = traitement.error instanceof ErreurApi ? traitement.error.erreurDuChamp("motif") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = valeurDuChamp(new FormData(evenement.currentTarget), "motif");
    traitement.mutate({ cle: anomalie.cle, siteId: anomalie.siteId, decision, motif }, { onSuccess: onFermer });
  };
  return (
    <form onSubmit={envoyer} noValidate>
      <fieldset className="decisions-anomalie">
        <legend>{t("pilotage.anomalies.decision")}</legend>
        {DECISIONS_ANOMALIE.map((choix) => (
          <div className="case" key={choix}>
            <input type="radio" id={`${id}-${choix}`} name="decision" value={choix} checked={decision === choix}
              onChange={() => { setDecision(choix); }} />
            <label htmlFor={`${id}-${choix}`}>{t(`pilotage.anomalies.decisions.${choix}`)}</label>
          </div>
        ))}
      </fieldset>
      <div className="champ">
        <label htmlFor={`${id}-motif`}>{t("pilotage.anomalies.motif")}</label>
        <p id={`${id}-aide`}>{t("pilotage.anomalies.aideMotif", { maximum: MOTIF_MAX })}</p>
        <textarea id={`${id}-motif`} name="motif" rows={3} maxLength={MOTIF_MAX} aria-required={exigeMotif(decision)}
          aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
        {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      </div>
      {traitement.error !== null && code === undefined && <AlerteErreur erreur={traitement.error} />}
      <div className="actions">
        <button type="submit" className="principal" disabled={traitement.isPending}>{t("pilotage.anomalies.enregistrer")}</button>
      </div>
    </form>
  );
}

/**
 * Examen d'une anomalie (maquette 24) : facteurs, analyses faussées, liens vers l'écran où corriger et l'historique de la donnée,
 * puis décision ajoutée au registre.
 */
export function ModaleExaminerAnomalie({ anomalie, formats, onFermer }: Proprietes) {
  const { t } = formats;
  return (
    <ModaleDialogue titre={t("pilotage.anomalies.examinerTitre")} onFermer={onFermer}>
      <p>{formats.phrase(anomalie)}</p>
      <p><span className="pastille">{t(`pilotage.anomalies.etat.${anomalie.etat}`)}</span></p>
      <Explication anomalie={anomalie} formats={formats} />
      <div className="actions liens-anomalie">
        <Link to={cheminCorrection(anomalie)} className="bouton">{t("pilotage.anomalies.corriger")}</Link>
        <Link to={cheminHistorique(anomalie)} className="bouton">{t("pilotage.anomalies.historique")}</Link>
      </div>
      <FormulaireDecision anomalie={anomalie} formats={formats} onFermer={onFermer} />
    </ModaleDialogue>
  );
}
