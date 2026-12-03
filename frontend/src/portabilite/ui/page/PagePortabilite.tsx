import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRegistreExports } from "../../application/cas-utilisation/usePortabilite";
import { RegistreExports } from "../composant/RegistreExports";
import { ModaleExportComplet } from "../modale/ModaleExportComplet";

/** Export complet du tenant (MT-09 a, UI-48) : demande motivée en modale, registre des exports paginé. */
export function PagePortabilite() {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [demande, setDemande] = useState(false);
  const registre = useRegistreExports(page);
  return (
    <main>
      <h1>{t("portabilite.titre")}</h1>
      <p>{t("portabilite.explication")}</p>
      <div className="actions"><button type="button" className="principal" onClick={() => { setDemande(true); }}>{t("portabilite.demande.titre")}</button></div>
      <section aria-labelledby="titre-registre-exports">
        <h2 id="titre-registre-exports">{t("portabilite.registre.titre")}</h2>
        {registre.isPending && <p role="status">{t("commun.chargement")}</p>}
        {registre.isError && <AlerteErreur erreur={registre.error} />}
        {registre.data?.total === 0 && <p>{t("portabilite.registre.aucun")}</p>}
        {registre.data !== undefined && registre.data.total > 0 && (
          <>
            <RegistreExports exports={registre.data.elements} />
            <Pagination page={registre.data.page} totalPages={registre.data.totalPages} onChanger={setPage} />
          </>
        )}
      </section>
      {demande && <ModaleExportComplet onFermer={() => { setDemande(false); }} />}
    </main>
  );
}
