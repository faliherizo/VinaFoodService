import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useFermerInstallation } from "../../application/cas-utilisation/useFermerInstallation";
import type { Installation } from "../../domaine/modele/Installation";

interface Proprietes {
  readonly installation: Installation;
  readonly onFermer: () => void;
}

/** Confirmation de fermeture : l'installation est active jusqu'à la veille de la date saisie. */
export function ModaleFermetureInstallation({ installation, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const fermeture = useFermerInstallation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const date = valeurDuChamp(new FormData(evenement.currentTarget), "date");
    fermeture.mutate({ installation: installation.id, date }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("organisation.fermeture.titre", { code: installation.code })} onFermer={onFermer}>
      <p>{t("organisation.fermeture.explication")}</p>
      {fermeture.isError && <AlerteErreur erreur={fermeture.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("organisation.fermeture.date")} nom="date" type="date" erreur={fermeture.error} />
        <button type="submit" disabled={fermeture.isPending}>{t("organisation.fermeture.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
