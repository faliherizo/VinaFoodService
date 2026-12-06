import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useLots } from "../../application/cas-utilisation/useInventaire";
import type { Lot, Reference } from "../../domaine/modele/Inventaire";
import { ErreurLecture } from "./ErreurLecture";
import { EtiquetteEcheance } from "./EtiquetteEcheance";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly siteId: string;
  readonly unites: readonly Reference[];
}

function Ligne({ lot, unites }: { readonly lot: Lot; readonly unites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const jour = (valeur: string | null) => (valeur === null ? "—" : formaterDateCivile(valeur, i18n.language));
  return (
    <tr>
      <th scope="row">{lot.nom === "" ? t("inventaire.denreeInconnue") : lot.nom}</th>
      <td data-libelle={t("inventaire.lots.numero")}>{lot.numero ?? t("inventaire.lots.sansNumero")}</td>
      <td data-libelle={t("inventaire.lots.peremption")}>{jour(lot.peremption)}</td>
      <td className="nombre" data-libelle={t("inventaire.lots.restant")}>{quantite(lot.quantiteRestante, lot.uniteId)}</td>
      <td data-libelle={t("inventaire.lots.lieu")}>{lot.lieu?.nom ?? "—"}</td>
      <td data-libelle={t("inventaire.lots.congeleLe")}>{jour(lot.congeleLe)}</td>
      <td data-libelle={t("inventaire.lots.echeance")}>
        {lot.echeance === null ? t("inventaire.lots.aucuneEcheance") : <EtiquetteEcheance echeance={lot.echeance} cle="lots" />}
      </td>
    </tr>
  );
}

function TableauLots({ lots, unites }: { readonly lots: readonly Lot[]; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.lots.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.lots.denree")}</th>
          <th scope="col">{t("inventaire.lots.numero")}</th>
          <th scope="col">{t("inventaire.lots.peremption")}</th>
          <th scope="col" className="nombre">{t("inventaire.lots.restant")}</th>
          <th scope="col">{t("inventaire.lots.lieu")}</th>
          <th scope="col">{t("inventaire.lots.congeleLe")}</th>
          <th scope="col">{t("inventaire.lots.echeance")}</th>
        </tr>
      </thead>
      <tbody>{lots.map((lot) => <Ligne key={lot.id} lot={lot} unites={unites} />)}</tbody>
    </table>
  );
}

/** Onglet « Lots et péremption » (VF-12, EF-34) : lots restants du premier périmé ; filtre de ceux qui approchent de l'échéance. */
export function PanneauLots({ siteId, unites }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [aEcheance, setAEcheance] = useState(false);
  const [page, setPage] = useState(1);
  const lots = useLots(siteId, aEcheance, page);
  return (
    <>
      <p>{t("inventaire.lots.explication")}</p>
      <div className="case">
        <input id={id} type="checkbox" checked={aEcheance} onChange={(evenement) => { setAEcheance(evenement.currentTarget.checked); setPage(1); }} />
        <label htmlFor={id}>{t("inventaire.lots.seulementAEcheance")}</label>
      </div>
      {lots.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lots.isError && <ErreurLecture erreur={lots.error} />}
      {lots.data?.elements.length === 0 && <p>{t(aEcheance ? "inventaire.lots.aucunAEcheance" : "inventaire.lots.aucun")}</p>}
      {lots.data !== undefined && lots.data.elements.length > 0 && (
        <>
          <TableauLots lots={lots.data.elements} unites={unites} />
          <Pagination page={lots.data.page} totalPages={lots.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}
