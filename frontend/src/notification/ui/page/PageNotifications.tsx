import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useBoiteEnvoi, useDestinataires } from "../../application/cas-utilisation/useNotifications";
import { BoiteEnvoi } from "../composant/BoiteEnvoi";
import { DestinatairesNotification } from "../composant/DestinatairesNotification";

/** Notifications courriel du tenant (MT-08 a, UI-46) : destinataires par type, puis boîte d'envoi paginée. */
export function PageNotifications() {
  const { t } = useTranslation();
  const destinataires = useDestinataires();
  const [page, setPage] = useState(1);
  const boite = useBoiteEnvoi(page);
  return (
    <main>
      <h1>{t("notification.titre")}</h1>
      <p>{t("notification.explication")}</p>
      {destinataires.isPending && <p role="status">{t("commun.chargement")}</p>}
      {destinataires.isError && <AlerteErreur erreur={destinataires.error} />}
      {destinataires.data !== undefined && <DestinatairesNotification designes={destinataires.data} />}
      <section aria-labelledby="titre-boite">
        <h2 id="titre-boite">{t("notification.boite.titre")}</h2>
        {boite.isError && <AlerteErreur erreur={boite.error} />}
        {boite.data?.total === 0 && <p>{t("notification.boite.aucune")}</p>}
        {boite.data !== undefined && boite.data.total > 0 && (
          <>
            <BoiteEnvoi notifications={boite.data.elements} />
            <Pagination page={boite.data.page} totalPages={boite.data.totalPages} onChanger={setPage} />
          </>
        )}
      </section>
    </main>
  );
}
