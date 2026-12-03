import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterTenant } from "../../application/cas-utilisation/usePortabilite";

/** Demande d'export complet (MT-09 a, règle 4) : avertissement de divulgation, motif obligatoire, archive enregistrée. */
export function ModaleExportComplet({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const exporter = useExporterTenant();
  const enregistrer = useEnregistrerFichier();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    exporter.mutate(valeurDuChamp(new FormData(evenement.currentTarget), "motif"),
      { onSuccess: (fichier) => { enregistrer(fichier); onFermer(); } });
  };
  return (
    <ModaleDialogue titre={t("portabilite.demande.titre")} onFermer={onFermer}>
      <p>{t("portabilite.demande.avertissement")}</p>
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("portabilite.demande.motif")} nom="motif" erreur={exporter.error} aide={t("portabilite.demande.aideMotif")} />
        <button type="submit" className="principal" disabled={exporter.isPending}>
          {exporter.isPending ? t("portabilite.demande.enCours") : t("portabilite.demande.exporter")}
        </button>
      </form>
    </ModaleDialogue>
  );
}
