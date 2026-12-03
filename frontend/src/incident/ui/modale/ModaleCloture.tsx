import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useClore } from "../../application/cas-utilisation/useIncident";

/** Clôture par le rapport post-événement (ST-12 a, règle 4) : définitive ; chaque partie est obligatoire. */
export function ModaleCloture({ id, onFermer }: { readonly id: string; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const clore = useClore(id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const d = new FormData(evenement.currentTarget);
    clore.mutate({ causes: valeurDuChamp(d, "causes"), actions: valeurDuChamp(d, "actions"), mesuresPreventives: valeurDuChamp(d, "mesuresPreventives") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("incident.fiche.clore")} onFermer={onFermer}>
      <p>{t("incident.fiche.avertissementCloture")}</p>
      {clore.isError && <AlerteErreur erreur={clore.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("incident.rapport.causes")} nom="causes" erreur={clore.error} />
        <ChampFormulaire libelle={t("incident.rapport.actions")} nom="actions" erreur={clore.error} />
        <ChampFormulaire libelle={t("incident.rapport.mesuresPreventives")} nom="mesuresPreventives" erreur={clore.error} />
        <button type="submit" className="principal" disabled={clore.isPending}>{t("incident.fiche.clore")}</button>
      </form>
    </ModaleDialogue>
  );
}
