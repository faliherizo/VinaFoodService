import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDeciderDemande } from "../../application/cas-utilisation/useTraiteur";
import { ChampTraiteur } from "../composant/ChampTraiteur";

interface Proprietes {
  readonly demandeId: string;
  readonly onRefusee: () => void;
  readonly onFermer: () => void;
}

/** Refus avec un motif écrit, que le résident lira dans « Mes demandes » ; destructeur, confirmé dans cette modale. */
export function ModaleRefus({ demandeId, onRefusee, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const refus = useDeciderDemande();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    refus.mutate({ demandeId, decision: "REFUSER", message: valeurDuChamp(new FormData(evenement.currentTarget), "message"),
      proposition: [] }, { onSuccess: onRefusee });
  };
  return (
    <ModaleDialogue titre={t("traiteur.refus.titre")} onFermer={onFermer}>
      <p>{t("traiteur.refus.explication")}</p>
      {refus.isError && <AlerteErreur erreur={refus.error} />}
      <form onSubmit={soumettre} noValidate aria-label={t("traiteur.refus.titre")}>
        <ChampTraiteur libelle={t("traiteur.refus.motif")} nom="message" multiligne erreur={refus.error} />
        <button type="submit" className="destructeur" disabled={refus.isPending}>{t("traiteur.refus.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
