import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useConsultations } from "../../application/cas-utilisation/usePreuves";
import type { CriteresConsultations } from "../../domaine/modele/Preuves";
import { FiltresConsultations } from "../composant/FiltresConsultations";
import { IsolementTenant } from "../composant/IsolementTenant";
import { TableauConsultations } from "../composant/TableauConsultations";
import { ModaleDossierPreuves } from "../modale/ModaleDossierPreuves";

const AUCUN: CriteresConsultations = { acteur: "", debut: "", fin: "" };

/** Preuves de vérification (MT-09 c, UI-49) : isolement, journal des consultations sensibles, dossier de preuves en modale. */
export function PagePreuves() {
  const { t } = useTranslation();
  const [criteres, setCriteres] = useState(AUCUN);
  const [page, setPage] = useState(1);
  const [dossier, setDossier] = useState(false);
  const consultations = useConsultations(criteres, page);
  return (
    <main>
      <h1>{t("audit.preuves.page")}</h1>
      <p>{t("audit.preuves.explication")}</p>
      <div className="actions"><button type="button" className="principal" onClick={() => { setDossier(true); }}>{t("audit.preuves.titre")}</button></div>
      <IsolementTenant />
      <section aria-labelledby="titre-consultations">
        <h2 id="titre-consultations">{t("audit.consultations.titre")}</h2>
        <FiltresConsultations erreur={consultations.error} onFiltrer={(nouveaux) => { setCriteres(nouveaux); setPage(1); }} />
        {consultations.isError && <AlerteErreur erreur={consultations.error} />}
        {consultations.isPending && <p role="status">{t("commun.chargement")}</p>}
        {consultations.data?.total === 0 && <p>{t("audit.consultations.aucune")}</p>}
        {consultations.data !== undefined && consultations.data.total > 0 && (
          <>
            <TableauConsultations consultations={consultations.data.elements} />
            <Pagination page={consultations.data.page} totalPages={consultations.data.totalPages} onChanger={setPage} />
          </>
        )}
      </section>
      {dossier && <ModaleDossierPreuves onFermer={() => { setDossier(false); }} />}
    </main>
  );
}
