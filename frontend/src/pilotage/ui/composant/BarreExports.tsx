import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterRapport } from "../../application/cas-utilisation/usePilotage";
import type { FormatExport, ParametresRapport } from "../../domaine/modele/Rapport";
import type { FormatsRapport } from "./useFormatsRapport";

interface Proprietes {
  readonly parametres: ParametresRapport;
  readonly formats: FormatsRapport;
}

const FORMATS: readonly FormatExport[] = ["csv", "pdf"];

/** « Exporter en CSV », « Exporter en PDF » : le rapport produit, entier, téléchargé par requête authentifiée. */
export function BarreExports({ parametres, formats }: Proprietes) {
  const { t } = formats;
  const exporter = useExporterRapport();
  const enregistrer = useEnregistrerFichier();
  return (
    <div className="exports-rapport">
      <div className="actions">
        {FORMATS.map((format) => (
          <button key={format} type="button" disabled={exporter.isPending}
            onClick={() => exporter.mutate({ parametres, format }, { onSuccess: enregistrer })}>
            {t(`pilotage.export.${format}`)}
          </button>
        ))}
      </div>
      {exporter.isPending && <p role="status">{t("pilotage.export.enCours")}</p>}
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
    </div>
  );
}
