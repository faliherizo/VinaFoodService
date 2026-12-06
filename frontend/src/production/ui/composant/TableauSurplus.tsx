import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useSurplus } from "../../application/cas-utilisation/useProduction";
import type { ReferencesProduction } from "../../domaine/modele/Production";
import { libelleReference } from "../../domaine/regle/production";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
  readonly references: ReferencesProduction;
}

/** Surplus du site encore utilisables ce jour-là, par date limite (EF-45) ; le réemploi sera proposé par le menu (VF-19). */
export function TableauSurplus({ siteId, jour, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const [page, setPage] = useState(1);
  const surplus = useSurplus(siteId, jour, page);
  if (surplus.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (surplus.isError) return <AlerteErreur erreur={surplus.error} />;
  if (surplus.data.elements.length === 0) return <p>{t("production.surplus.aucun")}</p>;
  return (
    <>
      <table className="tableau-registre">
        <caption>{t("production.surplus.disponibles")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("production.surplus.mets")}</th>
            <th scope="col">{t("production.surplus.quantite")}</th>
            <th scope="col">{t("production.surplus.repas")}</th>
            <th scope="col">{t("production.surplus.lieu")}</th>
            <th scope="col">{t("production.surplus.limiteCourte")}</th>
            <th scope="col">{t("production.surplus.reemploi")}</th>
          </tr>
        </thead>
        <tbody>
          {surplus.data.elements.map((element) => (
            <tr key={element.id}>
              <th scope="row">{element.nomMets}</th>
              <td data-libelle={t("production.surplus.quantite")}>
                {t("production.portions", { quantite: formaterNombre(element.portions, i18n.language) })}
              </td>
              <td data-libelle={t("production.surplus.repas")}>{libelleReference(references.typesRepas, element.typeRepasId, i18n.language)}</td>
              <td data-libelle={t("production.surplus.lieu")}>{element.nomLieu ?? element.lieuId}</td>
              <td data-libelle={t("production.surplus.limiteCourte")}>{formaterDateCivile(element.utiliserAuPlusTard, i18n.language)}</td>
              <td data-libelle={t("production.surplus.reemploi")}>{t(`production.surplus.etatReemploi.${element.reemploi}`)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <Pagination page={surplus.data.page} totalPages={surplus.data.totalPages} onChanger={setPage} />
    </>
  );
}
