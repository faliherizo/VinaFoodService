import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRegistreEvenements, useSeuils } from "../../application/cas-utilisation/useIncident";
import { SeuilsDetection } from "../composant/SeuilsDetection";
import { TableauEvenements } from "../composant/TableauEvenements";

/** Événements de sécurité (ST-12 a, UI-51) : seuils de détection, registre paginé. */
export function PageSecurite() {
  const { t } = useTranslation();
  const seuils = useSeuils();
  const [page, setPage] = useState(1);
  const registre = useRegistreEvenements(page);
  return (
    <main>
      <h1>{t("incident.titre")}</h1>
      <p>{t("incident.explication")}</p>
      {seuils.isError && <AlerteErreur erreur={seuils.error} />}
      {seuils.data !== undefined && <SeuilsDetection seuils={seuils.data} />}
      <section aria-labelledby="titre-registre-securite">
        <h2 id="titre-registre-securite">{t("incident.registre.titre")}</h2>
        {registre.isPending && <p role="status">{t("commun.chargement")}</p>}
        {registre.isError && <AlerteErreur erreur={registre.error} />}
        {registre.data?.total === 0 && <p>{t("incident.registre.aucun")}</p>}
        {registre.data !== undefined && registre.data.total > 0 && (
          <>
            <TableauEvenements evenements={registre.data.elements} />
            <Pagination page={registre.data.page} totalPages={registre.data.totalPages} onChanger={setPage} />
          </>
        )}
      </section>
    </main>
  );
}
