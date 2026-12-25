import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTransitionCommande } from "../../application/cas-utilisation/useCommandes";
import type { Commande } from "../../domaine/modele/Commande";
import { motifCycle } from "../../domaine/regle/commandes";

const MOTIF_INVALIDE = "approvisionnement.commande.motif-annulation-invalide";

/**
 * Annulation motivée d'une commande (VF-92, CA-5) : le motif (1 à 500 caractères) est vérifié avant l'envoi, sur la version lue ; un
 * refus sans champ (réception commencée, déjà annulée, version dépassée) est annoncé en alerte.
 */
export function ModaleAnnulation({ commande, onFermer }: { readonly commande: Commande; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const annulation = useTransitionCommande(commande.id);
  const [refusLocal, setRefusLocal] = useState<ErreurApi | null>(null);
  const erreur = refusLocal ?? annulation.error;
  const annuler = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = motifCycle(valeurDuChamp(new FormData(evenement.currentTarget), "motif"));
    setRefusLocal(motif === null ? new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: MOTIF_INVALIDE }]) : null);
    if (motif === null) return;
    annulation.mutate({ nature: "annulation", motif, version: commande.version }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("approvisionnement.cycle.annulation.titre", { numero: commande.numero })} onFermer={onFermer}>
      <form onSubmit={annuler} noValidate>
        <p>{t("approvisionnement.cycle.annulation.explication")}</p>
        <ChampFormulaire libelle={t("approvisionnement.cycle.annulation.motif")} nom="motif" erreur={erreur}
          aide={t("approvisionnement.cycle.aideMotif")} />
        {erreur !== null && !(erreur instanceof ErreurApi && erreur.erreurDuChamp("motif") !== undefined) && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={annulation.isPending}>{t("approvisionnement.cycle.annulation.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
