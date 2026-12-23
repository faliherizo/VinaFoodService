import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterAnomalies } from "../../application/cas-utilisation/useAnomalies";
import type { FiltresAnomalies } from "../../domaine/modele/Anomalie";
import type { FormatsAnomalies } from "./useFormatsAnomalies";

interface Proprietes {
  readonly filtres: FiltresAnomalies;
  readonly formats: FormatsAnomalies;
}

/**
 * « Exporter en CSV » (VF-83, maquette 24) : toutes les anomalies des filtres de l'adresse, mises en forme par le serveur et
 * téléchargées par requête authentifiée ; l'export en préparation est annoncé, un refus affiché.
 */
export function ExportAnomalies({ filtres, formats }: Proprietes) {
  const { t } = formats;
  const exporter = useExporterAnomalies();
  const enregistrer = useEnregistrerFichier();
  return (
    <div className="exports-rapport">
      <div className="actions">
        <button type="button" disabled={exporter.isPending} onClick={() => exporter.mutate(filtres, { onSuccess: enregistrer })}>
          {t("pilotage.anomalies.exporter")}
        </button>
      </div>
      {exporter.isPending && <p role="status">{t("pilotage.anomalies.exportEnCours")}</p>}
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
    </div>
  );
}
