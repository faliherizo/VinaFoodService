import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTransitionCommande } from "../../application/cas-utilisation/useCommandes";
import type { Commande } from "../../domaine/modele/Commande";

/** Retour au chef avec ce qu'il faut corriger (1 à 2 000 caractères), sur la version lue. */
export function ModaleRetourCommande({ commande, onFermer }: { readonly commande: Commande; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const id = useId();
  const retour = useTransitionCommande(commande.id);
  const code = retour.error instanceof ErreurApi ? retour.error.erreurDuChamp("commentaire") : undefined;
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const commentaire = valeurDuChamp(new FormData(evenement.currentTarget), "commentaire");
    retour.mutate({ nature: "retour", commentaire, version: commande.version }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("approvisionnement.retour.titre", { numero: commande.numero })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("approvisionnement.retour.commentaire")}</label>
          <p id={`${id}-aide`}>{t("approvisionnement.retour.aide")}</p>
          <textarea id={id} name="commentaire" rows={5} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </div>
        {retour.error !== null && code === undefined && <AlerteErreur erreur={retour.error} />}
        <div className="actions">
          <button type="submit" disabled={retour.isPending}>{t("approvisionnement.retour.envoyer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
