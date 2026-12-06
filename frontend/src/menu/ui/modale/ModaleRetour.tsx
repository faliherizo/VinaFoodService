import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTransitionCycle } from "../../application/cas-utilisation/useComposition";
import type { Cycle } from "../../domaine/modele/Cycle";

interface Proprietes {
  readonly cycle: Cycle;
  readonly onFermer: () => void;
}

/** Retour du cycle soumis avec un commentaire (gestion de contrats, ADR 0120) : 1 à 2 000 caractères, sur la version lue. */
export function ModaleRetour({ cycle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const retour = useTransitionCycle(cycle.id);
  const code = retour.error instanceof ErreurApi ? retour.error.erreurDuChamp("commentaire") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const commentaire = valeurDuChamp(new FormData(evenement.currentTarget), "commentaire");
    retour.mutate({ nature: "retour", version: cycle.version, commentaire }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.retour.titre", { nom: cycle.nom })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("menu.retour.commentaire")}</label>
          <p id={`${id}-aide`}>{t("menu.retour.aide")}</p>
          <textarea id={id} name="commentaire" rows={5} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </div>
        {retour.error !== null && code === undefined && <AlerteErreur erreur={retour.error} />}
        <div className="actions">
          <button type="submit" disabled={retour.isPending}>{t("menu.retour.envoyer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
