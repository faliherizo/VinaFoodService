import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useJournal } from "../../application/cas-utilisation/useLecturesAudit";
import type { CriteresJournal, EntreeJournal } from "../../domaine/modele/Journal";
import { ModaleExportJournal } from "../modale/ModaleExportJournal";
import { ModaleVersions } from "../modale/ModaleVersions";
import { FiltresJournal } from "../composant/FiltresJournal";
import { TableauJournal } from "../composant/TableauJournal";
import { VerificationJournal } from "../composant/VerificationJournal";

const AUCUN: CriteresJournal = { famille: "", acteur: "", debut: "", fin: "" };

/** Journal de configuration du tenant (MT-05, UI-15 / UI-43) : qui a changé quoi et quand, versions, intégrité, preuve exportable. */
export function PageJournal() {
  const { t } = useTranslation();
  const [criteres, setCriteres] = useState(AUCUN);
  const [page, setPage] = useState(1);
  const [versions, setVersions] = useState<EntreeJournal | null>(null);
  const [export_, setExport] = useState(false);
  const journal = useJournal(criteres, page);
  return (
    <main>
      <h1>{t("audit.journal.titre")}</h1>
      <p>{t("audit.journal.explication")}</p>
      <div className="actions"><button type="button" onClick={() => { setExport(true); }}>{t("audit.export.titre")}</button></div>
      <FiltresJournal erreur={journal.error} onFiltrer={(nouveaux) => { setCriteres(nouveaux); setPage(1); }} />
      {journal.isError && <AlerteErreur erreur={journal.error} />}
      {journal.isPending && <p role="status">{t("commun.chargement")}</p>}
      {journal.data?.total === 0 && <p>{t("audit.journal.aucune")}</p>}
      {journal.data !== undefined && journal.data.total > 0 && (
        <>
          <TableauJournal entrees={journal.data.elements} onVersions={setVersions} />
          <Pagination page={journal.data.page} totalPages={journal.data.totalPages} onChanger={setPage} />
        </>
      )}
      <VerificationJournal />
      {versions !== null && <ModaleVersions entree={versions} onFermer={() => { setVersions(null); }} />}
      {export_ && <ModaleExportJournal onFermer={() => { setExport(false); }} />}
    </main>
  );
}
