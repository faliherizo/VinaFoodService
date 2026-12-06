import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAppliquerLot } from "../../application/cas-utilisation/useReprise";
import type { LotReprise } from "../../domaine/modele/Reprise";
import { actionDuLot, numeroLot } from "../../domaine/regle/reprise";
import { AlerteEcritureReprise } from "../composant/AlerteEcritureReprise";

interface Proprietes {
  readonly lot: LotReprise;
  /** Lot appliqué : la page annonce son verdict. */
  readonly onApplique: (lot: LotReprise) => void;
  readonly onFermer: () => void;
}

/**
 * Confirmation de l'application d'un lot, ou de son rejeu (EF-59) : une transaction par lot, sur la version lue ; une clé déjà
 * présente reste inchangée, rien ne se duplique.
 */
export function ModaleApplication({ lot, onApplique, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const application = useAppliquerLot();
  const action = actionDuLot(lot.etat);
  const numero = numeroLot(lot.numero);
  const confirmer = () => application.mutate({ id: lot.id, version: lot.version }, { onSuccess: (applique) => {
    onApplique(applique);
    onFermer();
  } });
  return (
    <ModaleDialogue titre={t(`integration.reprise.lots.${action}Le`, { numero })} onFermer={onFermer}>
      {application.isError && <AlerteEcritureReprise erreur={application.error} onRechargee={onFermer} />}
      <p>{t(`integration.reprise.application.explication.${action}`, { count: lot.lignes.aAppliquer, total: lot.lignes.total })}</p>
      <p>{t("integration.reprise.application.idempotence")}</p>
      <div className="actions">
        <button type="button" disabled={application.isPending} onClick={confirmer}>
          {t(`integration.reprise.application.confirmer.${action}`)}
        </button>
      </div>
    </ModaleDialogue>
  );
}
