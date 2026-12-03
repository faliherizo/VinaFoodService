import { useTranslation } from "react-i18next";
import type { Locataire } from "../../domaine/modele/Locataire";

interface Proprietes {
  readonly locataire: Locataire;
  readonly estDetruit: boolean;
  readonly onSuspendre: () => void;
  readonly onReactiver: () => void;
}

/** Suspendre un tenant actif, réactiver un tenant suspendu non détruit (MT-01 bis, règles 4 et 5). */
export function ActionsStatut({ locataire, estDetruit, onSuspendre, onReactiver }: Proprietes) {
  const { t } = useTranslation();
  if (estDetruit) return null;
  return (
    <div className="actions">
      {locataire.statut === "ACTIF"
        ? <button type="button" onClick={onSuspendre}>{t("plateforme.suspension.titre")}</button>
        : <button type="button" onClick={onReactiver}>{t("plateforme.reactivation.titre")}</button>}
    </div>
  );
}
