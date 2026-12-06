import { useId, type MouseEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { useDeciderRecommandation, useRecalculerRecommandations } from "../../application/cas-utilisation/useRecommandations";
import type { ReferenceMenu } from "../../domaine/modele/Composition";
import type { DemandeRecommandations, Proposition, Recommandations } from "../../domaine/modele/Recommandation";
import { libelleDe } from "../../domaine/regle/composition";
import { estAcceptable, natureProposition } from "../../domaine/regle/recommandation";
import { AlerteDecision } from "./AlerteDecision";
import { ListeFacteursRecommandation } from "./ListeFacteursRecommandation";

type Traduction = ReturnType<typeof useTranslation>["t"];

/** Nom complet d'une proposition : jour, date, repas, mets proposé et mets remplacé (ou ajout, ou réemploi d'un surplus). */
export function titreProposition(proposition: Proposition, typesRepas: readonly ReferenceMenu[], t: Traduction, langue: string): string {
  return t(`menu.recommandation.proposition.${natureProposition(proposition)}`, { jour: proposition.jour,
    date: formaterDateCivile(proposition.date, langue), repas: libelleDe(typesRepas, proposition.typeRepasId, langue),
    propose: proposition.propose.nom, remplace: proposition.remplace?.nom ?? "" });
}

interface Proprietes {
  readonly proposition: Proposition;
  readonly recommandations: Recommandations;
  readonly demande: DemandeRecommandations;
  readonly typesRepas: readonly ReferenceMenu[];
  readonly peutDecider: boolean;
  readonly onDecidee: (annonce: string) => void;
  readonly onRefuser: (proposition: Proposition, titre: string, commande: HTMLElement) => void;
}

/**
 * Carte d'une proposition (maquette 10) : section titrée de ce qui change, facteurs en liste, « Accepter » et « Refuser » nommant la
 * proposition. Un cycle qui ne se modifie plus rend l'acceptation d'un changement non daté indisponible, et le dit.
 */
export function CarteProposition({ proposition, recommandations, demande, typesRepas, peutDecider, onDecidee, onRefuser }: Proprietes) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const decision = useDeciderRecommandation();
  const recalculer = useRecalculerRecommandations();
  const titre = titreProposition(proposition, typesRepas, t, i18n.language);
  const acceptable = estAcceptable(proposition, recommandations);
  const accepter = () => {
    decision.mutate({ demande, cle: proposition.cle, decision: "ACCEPTEE", motif: null, version: recommandations.version },
      { onSuccess: () => onDecidee(t("menu.recommandation.acceptee", { titre })) });
  };
  return (
    <section aria-labelledby={`${id}-titre`} className="carte-a-utiliser carte-proposition">
      <h3 id={`${id}-titre`}>{titre}</h3>
      {proposition.datee && <p>{t("menu.recommandation.datee")}</p>}
      <h4>{t("menu.recommandation.facteursProposition")}</h4>
      <ListeFacteursRecommandation facteurs={proposition.facteurs} t={t} langue={i18n.language} />
      {peutDecider && !acceptable && <p>{t("menu.recommandation.nonModifiable", { etat: t(`menu.etat.${recommandations.etat}`) })}</p>}
      {decision.error !== null && <AlerteDecision erreur={decision.error} onRecalculer={() => { decision.reset(); void recalculer(); }} />}
      {peutDecider && (
        <div className="actions">
          {acceptable && <button type="button" className="principal" disabled={decision.isPending} onClick={accepter}
            aria-label={t("menu.recommandation.accepter", { titre })}>{t("menu.recommandation.accepterCourt")}</button>}
          <button type="button" disabled={decision.isPending} aria-label={t("menu.recommandation.refuser", { titre })}
            onClick={(evenement: MouseEvent<HTMLButtonElement>) => onRefuser(proposition, titre, evenement.currentTarget)}>
            {t("menu.recommandation.refuserCourt")}</button>
        </div>
      )}
    </section>
  );
}
