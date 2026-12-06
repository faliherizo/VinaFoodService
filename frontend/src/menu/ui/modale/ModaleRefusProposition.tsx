import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDeciderRecommandation, useRecalculerRecommandations } from "../../application/cas-utilisation/useRecommandations";
import type { DemandeRecommandations, Proposition } from "../../domaine/modele/Recommandation";
import { MOTIF_MAXIMUM } from "../../domaine/regle/recommandation";
import { AlerteDecision } from "../composant/AlerteDecision";

interface Proprietes {
  readonly proposition: Proposition;
  readonly titre: string;
  readonly demande: DemandeRecommandations;
  readonly version: number;
  readonly onFermer: () => void;
  readonly onRefusee: (annonce: string) => void;
}

/**
 * Refus d'une proposition (ADR 0104) : motif obligatoire, de 1 à 500 caractères ; le refus et son motif sont tracés et la proposition
 * n'est plus proposée. Une erreur de champ est annoncée (`aria-live`) et reliée au champ.
 */
export function ModaleRefusProposition({ proposition, titre, demande, version, onFermer, onRefusee }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const refus = useDeciderRecommandation();
  const recalculer = useRecalculerRecommandations();
  const code = refus.error instanceof ErreurApi ? refus.error.erreurDuChamp("motif") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = valeurDuChamp(new FormData(evenement.currentTarget), "motif");
    refus.mutate({ demande, cle: proposition.cle, decision: "REFUSEE", motif, version },
      { onSuccess: () => { onRefusee(t("menu.recommandation.refusee", { titre })); onFermer(); } });
  };
  return (
    <ModaleDialogue titre={t("menu.recommandation.refus.titre", { titre })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate aria-label={t("menu.recommandation.refus.formulaire")}>
        <div className="champ">
          <label htmlFor={id}>{t("menu.recommandation.refus.motif")}</label>
          <p id={`${id}-aide`}>{t("menu.recommandation.refus.aide", { maximum: MOTIF_MAXIMUM })}</p>
          <textarea id={id} name="motif" rows={4} maxLength={MOTIF_MAXIMUM} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          <div aria-live="assertive">
            {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
          </div>
        </div>
        {refus.error !== null && code === undefined && (
          <AlerteDecision erreur={refus.error} onRecalculer={() => { void recalculer(); onFermer(); }} />
        )}
        <div className="actions">
          <button type="submit" disabled={refus.isPending}>{t("menu.recommandation.refus.envoyer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
