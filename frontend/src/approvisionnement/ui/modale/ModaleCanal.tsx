import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCanal, useReglerCanal } from "../../application/cas-utilisation/useCommandes";
import type { Canal } from "../../domaine/modele/Commande";

interface Proprietes {
  readonly fournisseurId: string;
  readonly fournisseur: string;
  readonly canal: Canal;
  readonly onFermer: () => void;
}

/** Courriel avisé de chaque bon émis au fournisseur (EF-37) ; vide : le fournisseur consulte ses bons dans le portail seulement. */
export function ModaleCanal({ fournisseurId, fournisseur, canal, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const regler = useReglerCanal(fournisseurId);
  const relecture = useCanal(fournisseurId);
  const erreur = regler.error;
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("courriel") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const courriel = valeurDuChamp(new FormData(evenement.currentTarget), "courriel").trim();
    regler.mutate({ courriel, version: canal.version }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("approvisionnement.canal.titre", { fournisseur })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("approvisionnement.canal.courriel")}</label>
          <p id={`${id}-aide`}>{t("approvisionnement.canal.aide")}</p>
          <input id={id} name="courriel" type="email" autoComplete="off" defaultValue={canal.courriel} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </div>
        {erreur instanceof ErreurApi && erreur.conflit !== null && (
          <AlerteConflitVersion conflit={erreur.conflit} enRechargement={relecture.isFetching}
            onRecharger={() => { void relecture.refetch().then(onFermer); }} />)}
        {erreur !== null && code === undefined && !(erreur instanceof ErreurApi && erreur.conflit !== null) && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={regler.isPending}>{t("approvisionnement.canal.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
