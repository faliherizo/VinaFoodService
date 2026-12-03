import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useVerification } from "../../application/cas-utilisation/useLecturesAudit";

/** Vérification de la chaîne d'empreintes à la demande (MT-05, CA-4) : intègre, ou premier rang altéré. */
export function VerificationJournal() {
  const { t } = useTranslation();
  const [demandee, setDemandee] = useState(false);
  const verification = useVerification(demandee);
  return (
    <section aria-labelledby="titre-verification">
      <h2 id="titre-verification">{t("audit.verification.titre")}</h2>
      <p>{t("audit.verification.explication")}</p>
      <button type="button" onClick={() => { setDemandee(true); void verification.refetch(); }}>{t("audit.verification.verifier")}</button>
      {verification.isError && <AlerteErreur erreur={verification.error} />}
      {verification.isFetching && <p role="status">{t("commun.chargement")}</p>}
      {verification.data !== undefined && !verification.isFetching && (
        <p role="status" className={verification.data.estIntegre ? "statut-integre" : "statut-altere"}>
          {verification.data.estIntegre ? t("audit.verification.integre", { entrees: verification.data.entrees })
            : t("audit.verification.altere", { rang: verification.data.premierRangAltere })}
        </p>
      )}
    </section>
  );
}
