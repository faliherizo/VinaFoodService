import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { UseQueryResult } from "@tanstack/react-query";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import type { PageReleves } from "../../domaine/modele/Licences";
import { FiltresReleves } from "./FiltresReleves";
import { TableauRelevesLicences } from "./TableauRelevesLicences";
import type { ConsultationReleves } from "./useConsultationReleves";

interface Proprietes {
  readonly consultation: ConsultationReleves;
  /** Historique lu pour ces jours et cette page : du tenant de la session, ou du tenant désigné par la console. */
  readonly releves: UseQueryResult<PageReleves>;
}

/** Historique des licences (VF-32, CA-8 et CA-9) : filtre « Du » / « Au », tableau paginé, état vide et erreur du serveur. */
export function SectionRelevesLicences({ consultation, releves }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  return (
    <section aria-labelledby={titre}>
      <h2 id={titre}>{t("licences.historique")}</h2>
      <FiltresReleves erreur={releves.error} onFiltrer={consultation.filtrer} />
      {releves.isError && <AlerteErreur erreur={releves.error} />}
      {releves.isPending && <p role="status">{t("commun.chargement")}</p>}
      {releves.data?.total === 0 && <p>{t("licences.aucun")}</p>}
      {releves.data !== undefined && releves.data.total > 0 && (
        <>
          <TableauRelevesLicences releves={releves.data.elements} />
          <Pagination page={releves.data.page} totalPages={releves.data.totalPages} onChanger={consultation.changerPage} />
        </>
      )}
    </section>
  );
}
