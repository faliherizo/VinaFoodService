import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterJournal } from "../../application/cas-utilisation/useCommandesAudit";

/** Export de preuve d'une période (MT-05, CA-5 ; ENF-025) : entrées et vérification de la chaîne, en CSV ou JSON. */
export function ModaleExportJournal({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const exporter = useExporterJournal();
  const enregistrer = useEnregistrerFichier();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    exporter.mutate({ debut: valeurDuChamp(donnees, "debut"), fin: valeurDuChamp(donnees, "fin"), format: valeurDuChamp(donnees, "format") },
      { onSuccess: (fichier) => { enregistrer(fichier); onFermer(); } });
  };
  return (
    <ModaleDialogue titre={t("audit.export.titre")} onFermer={onFermer}>
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("audit.journal.debut")} nom="debut" type="date" erreur={exporter.error} />
        <ChampFormulaire libelle={t("audit.journal.fin")} nom="fin" type="date" erreur={exporter.error} />
        <ChampSelection libelle={t("audit.export.format")} nom="format" erreur={exporter.error}
          options={[{ valeur: "CSV", libelle: t("audit.export.formats.CSV") }, { valeur: "JSON", libelle: t("audit.export.formats.JSON") }]} />
        <button type="submit" disabled={exporter.isPending}>{t("audit.export.exporter")}</button>
      </form>
    </ModaleDialogue>
  );
}
