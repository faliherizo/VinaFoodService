import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useDossierPreuves } from "../../application/cas-utilisation/usePreuves";

/** Dossier de preuves d'une période (MT-09 c, règle 3) : journal, consultations, isolement, manifeste ; archive enregistrée. */
export function ModaleDossierPreuves({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const produire = useDossierPreuves();
  const enregistrer = useEnregistrerFichier();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    produire.mutate({ debut: valeurDuChamp(donnees, "debut"), fin: valeurDuChamp(donnees, "fin") },
      { onSuccess: (fichier) => { enregistrer(fichier); onFermer(); } });
  };
  return (
    <ModaleDialogue titre={t("audit.preuves.titre")} onFermer={onFermer}>
      <p>{t("audit.preuves.contenu")}</p>
      {produire.isError && <AlerteErreur erreur={produire.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("audit.journal.debut")} nom="debut" type="date" erreur={produire.error} />
        <ChampFormulaire libelle={t("audit.journal.fin")} nom="fin" type="date" erreur={produire.error} />
        <button type="submit" className="principal" disabled={produire.isPending}>{t("audit.preuves.produire")}</button>
      </form>
    </ModaleDialogue>
  );
}
