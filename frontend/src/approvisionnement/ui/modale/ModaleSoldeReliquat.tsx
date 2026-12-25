import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useActionReception } from "../../application/cas-utilisation/useReceptions";
import type { Reception } from "../../domaine/modele/Reception";
import { motifSolde } from "../../domaine/regle/receptions";

const MOTIF_INVALIDE = "approvisionnement.reception.motif-solde-invalide";

interface Proprietes {
  readonly reception: Reception;
  readonly onSolde: () => void;
  readonly onFermer: () => void;
}

/**
 * Solde du reliquat (VF-91, EF-41) : le reste de la commande ne sera pas livré ; le motif (1 à 500 caractères) est exigé et vérifié avant
 * l'envoi, sur la version lue. Un refus porté par un autre champ, ou sans champ, est annoncé en alerte.
 */
export function ModaleSoldeReliquat({ reception, onSolde, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const action = useActionReception(reception.commande.id);
  const [refusLocal, setRefusLocal] = useState<ErreurApi | null>(null);
  const erreur = refusLocal ?? action.error;
  const solder = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = motifSolde(valeurDuChamp(new FormData(evenement.currentTarget), "motif"));
    setRefusLocal(motif === null ? new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: MOTIF_INVALIDE }]) : null);
    if (motif === null) return;
    action.mutate({ nature: "solde", motif, version: reception.version }, { onSuccess: onSolde });
  };
  return (
    <ModaleDialogue titre={t("approvisionnement.reception.reliquat.soldeTitre")} onFermer={onFermer}>
      <form onSubmit={solder} noValidate>
        <p>{t("approvisionnement.reception.reliquat.soldeExplication")}</p>
        <ChampFormulaire libelle={t("approvisionnement.reception.reliquat.motif")} nom="motif" erreur={erreur}
          aide={t("approvisionnement.reception.reliquat.aideMotif")} />
        {erreur !== null && !(erreur instanceof ErreurApi && erreur.erreurDuChamp("motif") !== undefined) && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={action.isPending}>{t("approvisionnement.reception.reliquat.solder")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
