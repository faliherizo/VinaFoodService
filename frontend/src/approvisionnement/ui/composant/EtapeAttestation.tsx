import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { ActionReception } from "../../application/cas-utilisation/useReceptions";
import type { Reception } from "../../domaine/modele/Reception";
import {
  articlesConstates, articlesRestants, articlesRetournes, estEnCours, estReliquatAttendu, estToutConstate,
} from "../../domaine/regle/receptions";

interface Proprietes {
  readonly reception: Reception;
  readonly peutRecevoir: boolean;
  readonly enCours: boolean;
  readonly onAgir: (action: ActionReception) => void;
  /** Reliquat attendu : retour à l'étape du bon pour la livraison suivante (VF-91). */
  readonly onLivraisonSuivante: () => void;
  /** Reliquat attendu : ouverture de la modale du solde (VF-91). */
  readonly onSolder: () => void;
}

/**
 * Case « J'atteste… » exigée avant l'envoi ; son refus est annoncé sous la case et relié par `aria-describedby`. S'il reste des
 * quantités à livrer, la case « Attendre le reliquat » garde le reste attendu (VF-91) ; décochée, l'attestation solde la commande.
 */
function FormulaireAttestation({ reception, enCours, onAgir }: Pick<Proprietes, "reception" | "enCours" | "onAgir">) {
  const { t } = useTranslation();
  const id = useId();
  const [atteste, setAtteste] = useState(false);
  const [reliquatAttendu, setReliquatAttendu] = useState(false);
  const [refus, setRefus] = useState(false);
  const restants = articlesRestants(reception).length;
  const attester = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRefus(!atteste);
    if (atteste) onAgir({ nature: "attestation", version: reception.version, reliquatAttendu: restants > 0 && reliquatAttendu });
  };
  return (
    <form onSubmit={attester} noValidate>
      {restants > 0 && (
        <>
          <p id={`${id}-reliquat`}>{t("approvisionnement.reception.reliquat.restants", { count: restants })}</p>
          <label className="case">
            <input type="checkbox" checked={reliquatAttendu} aria-describedby={`${id}-reliquat`}
              onChange={(evenement) => setReliquatAttendu(evenement.currentTarget.checked)} />
            {t("approvisionnement.reception.reliquat.attendre")}
          </label>
        </>)}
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

/** Reliquat de la réception attestée : attendu (livraison suivante ou solde), ou soldé avec son motif, qui et quand (VF-91). */
function EtatReliquat({ reception, peutRecevoir, onLivraisonSuivante, onSolder }: Omit<Proprietes, "enCours" | "onAgir">) {
  const { t, i18n } = useTranslation();
  const solde = reception.soldeReliquat;
  if (solde !== null) {
    return <p>{t("approvisionnement.reception.reliquat.solde", { motif: solde.motif, auteur: solde.par,
      jour: formaterDateCivile(solde.le.slice(0, 10), i18n.language) })}</p>;
  }
  if (!estReliquatAttendu(reception)) return null;
  return (
    <>
      <p>{t("approvisionnement.reception.reliquat.attendu")}</p>
      {peutRecevoir && (
        <div className="actions actions-reliquat">
          <button type="button" className="principal" onClick={onLivraisonSuivante}>
            {t("approvisionnement.reception.reliquat.livraisonSuivante")}</button>
          <button type="button" onClick={onSolder}>{t("approvisionnement.reception.reliquat.solder")}</button>
        </div>)}
    </>
  );
}

/** Étape 4 : récapitulatif constaté / retourné, puis attestation (EF-42) ; une fois attestée, qui l'a faite, quand, et le reliquat. */
export function EtapeAttestation({ reception, peutRecevoir, enCours, onAgir, onLivraisonSuivante, onSolder }: Proprietes) {
  const { t, i18n } = useTranslation();
  const attestee = reception.attestee;
  return (
    <>
      <p>{t("approvisionnement.reception.attestation.recapitulatif", { constates: articlesConstates(reception),
        total: reception.articles.length, retournes: articlesRetournes(reception).length })}</p>
      <p>{t("approvisionnement.reception.inventaire")}</p>
      {attestee !== null && <p>{t("approvisionnement.reception.attestation.attesteePar", { auteur: attestee.par,
        jour: formaterDateCivile(attestee.le.slice(0, 10), i18n.language) })}</p>}
      <EtatReliquat reception={reception} peutRecevoir={peutRecevoir} onLivraisonSuivante={onLivraisonSuivante} onSolder={onSolder} />
      {estEnCours(reception) && !estToutConstate(reception) && <p>{t("approvisionnement.reception.attestation.aConstater")}</p>}
      {estEnCours(reception) && peutRecevoir && <FormulaireAttestation reception={reception} enCours={enCours} onAgir={onAgir} />}
    </>
  );
}
