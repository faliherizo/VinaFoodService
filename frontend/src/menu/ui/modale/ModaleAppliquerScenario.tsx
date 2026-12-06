import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAppliquerScenario } from "../../application/cas-utilisation/useSimulations";
import type { ApplicationScenario } from "../../domaine/regle/simulation";

interface Proprietes {
  readonly application: ApplicationScenario;
  readonly onFermer: () => void;
  readonly onApplique: (annonce: string) => void;
}

/**
 * Confirmation de l'application d'un scénario au cycle (ADR 0151) : seuls ses remplacements de mets s'appliquent, par la commande
 * de composition, sur la version lue ; les règles bloquantes peuvent la refuser.
 */
export function ModaleAppliquerScenario({ application, onFermer, onApplique }: Proprietes) {
  const { t } = useTranslation();
  const mutation = useAppliquerScenario();
  const nom = application.nom;
  const appliquer = () => {
    mutation.mutate({ cycle: application.cycleId, scenario: application.scenarioId, version: application.version },
      { onSuccess: (version) => { onApplique(t("menu.simulation.application.reussie", { nom, version })); onFermer(); } });
  };
  return (
    <ModaleDialogue titre={t("menu.simulation.application.titre", { nom })} onFermer={onFermer}>
      <p>{t("menu.simulation.application.explication", { version: application.version })}</p>
      <div aria-live="assertive">{mutation.error !== null && <AlerteErreur erreur={mutation.error} />}</div>
      <div className="actions">
        <button type="button" disabled={mutation.isPending} onClick={appliquer}>{t("menu.simulation.application.confirmer")}</button>
      </div>
    </ModaleDialogue>
  );
}
