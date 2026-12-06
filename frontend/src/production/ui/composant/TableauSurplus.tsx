import { useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useReemplois, useSurplus } from "../../application/cas-utilisation/useProduction";
import type { ReemploiSurplus, ReferencesProduction, Surplus } from "../../domaine/modele/Production";
import { libelleReference } from "../../domaine/regle/production";
import { texteReemploi } from "../../domaine/regle/reemploi";

interface Proprietes {
  readonly siteId: string;
  readonly jour: string;
  readonly references: ReferencesProduction;
  /** `menu.lire` : le réemploi proposé par le menu (VF-19) est lu ; sans elle, l'état tenu par la production reste affiché. */
  readonly peutLireReemplois: boolean;
}

interface ProprietesLigne {
  readonly element: Surplus;
  readonly reemplois: readonly ReemploiSurplus[] | undefined;
  readonly references: ReferencesProduction;
}

/** Réemploi d'un surplus : celui du menu s'il est connu, sinon l'état tenu par la production (lecture refusée ou en échec). */
function ReemploiDuSurplus({ element, reemplois, references }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const reemploi = reemplois?.find((candidat) => candidat.surplusId === element.id);
  if (reemploi === undefined) return <>{t(`production.surplus.etatReemploi.${element.reemploi}`)}</>;
  const texte = texteReemploi(reemploi, references.typesRepas, i18n.language);
  return <>{t(texte.cle, texte.valeurs)}</>;
}

function LigneSurplus({ element, reemplois, references }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <th scope="row">{element.nomMets}</th>
      <td data-libelle={t("production.surplus.quantite")}>
        {t("production.portions", { quantite: formaterNombre(element.portions, i18n.language) })}
      </td>
      <td data-libelle={t("production.surplus.repas")}>{libelleReference(references.typesRepas, element.typeRepasId, i18n.language)}</td>
      <td data-libelle={t("production.surplus.lieu")}>{element.nomLieu ?? element.lieuId}</td>
      <td data-libelle={t("production.surplus.limiteCourte")}>{formaterDateCivile(element.utiliserAuPlusTard, i18n.language)}</td>
      <td data-libelle={t("production.surplus.reemploi")}>
        <ReemploiDuSurplus element={element} reemplois={reemplois} references={references} />
      </td>
    </tr>
  );
}

/**
 * Surplus du site encore utilisables ce jour-là, par date limite (EF-45), avec le réemploi proposé par le menu (EF-48, VF-19) lu par
 * la couche anticorruption de la production.
 */
export function TableauSurplus({ siteId, jour, references, peutLireReemplois }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const surplus = useSurplus(siteId, jour, page);
  const reemplois = useReemplois(siteId, jour, peutLireReemplois).data;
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
          {surplus.data.elements.map((element) => <LigneSurplus key={element.id} element={element} reemplois={reemplois}
            references={references} />)}
        </tbody>
      </table>
      <Pagination page={surplus.data.page} totalPages={surplus.data.totalPages} onChanger={setPage} />
    </>
  );
}
