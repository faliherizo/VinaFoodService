import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useApprouverDisposition, useDemanderDisposition } from "../../application/cas-utilisation/useRetention";
import type { ConfirmationDisposition } from "../composant/SectionDispositions";


interface Proprietes {
  readonly confirmation: ConfirmationDisposition;
  readonly onFermer: () => void;
}

/**
 * Confirmation d'une disposition (MT-08 c, règle 4, CA-2) : la demande ne détruit rien ; l'approbation, par une autre personne,
 * détruit définitivement les archives échues de la catégorie.
 */
export function ModaleConfirmationDisposition({ confirmation, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const demande = useDemanderDisposition();
  const approbation = useApprouverDisposition();
  const categorie = t(`retention.categorie.${confirmation.categorie}`);
  const estDemande = confirmation.nature === "demande";
  const mutation = estDemande ? demande : approbation;
  const confirmer = () => {
    if (confirmation.nature === "demande") demande.mutate(confirmation.categorie, { onSuccess: onFermer });
    else approbation.mutate(confirmation.disposition, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t(estDemande ? "retention.disposition.demander" : "retention.disposition.approuver", { categorie })}
      onFermer={onFermer}>
      {mutation.isError && <AlerteErreur erreur={mutation.error} />}
      <p>{t(estDemande ? "retention.disposition.explicationDemande" : "retention.disposition.explicationApprobation")}</p>
      <div className="actions">
        <button type="button" className="principal" disabled={mutation.isPending} onClick={confirmer}>
          {t(estDemande ? "retention.disposition.confirmerDemande" : "retention.disposition.confirmerApprobation")}
        </button>
        <button type="button" onClick={onFermer}>{t("retention.disposition.annuler")}</button>
      </div>
    </ModaleDialogue>
  );
}
