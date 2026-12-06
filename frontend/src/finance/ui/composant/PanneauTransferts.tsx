import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useTransferts } from "../../application/cas-utilisation/useFinance";
import type { ReferencesFinance, SensTransferts } from "../../domaine/modele/Finance";
import { TableauTransferts, type ActionsTransfert } from "./TableauTransferts";

interface Proprietes {
  readonly siteId: string;
  readonly sens: SensTransferts;
  readonly references: ReferencesFinance;
  readonly actions: ActionsTransfert;
}

/** Une page des transferts du site dans un sens, avec son état vide propre. */
export function PanneauTransferts({ siteId, sens, references, actions }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const transferts = useTransferts(siteId, sens, page);
  if (transferts.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (transferts.isError) return <AlerteErreur erreur={transferts.error} />;
  if (transferts.data.elements.length === 0) return <p>{t(`finance.vide.${sens}`)}</p>;
  return (
    <>
      <TableauTransferts transferts={transferts.data.elements} siteId={siteId} references={references} actions={actions} />
      <Pagination page={page} totalPages={transferts.data.totalPages} onChanger={setPage} />
    </>
  );
}
