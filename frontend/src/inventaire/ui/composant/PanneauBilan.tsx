import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useBilan } from "../../application/cas-utilisation/useInventaire";
import type { Periode, Reference } from "../../domaine/modele/Inventaire";
import { ChoixPeriode } from "./ChoixPeriode";
import { ErreurLecture } from "./ErreurLecture";
import { TableauBilan } from "./TableauBilan";

function ListeBilan({ siteId, periode, unites }: { readonly siteId: string; readonly periode: Periode; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const bilan = useBilan(siteId, periode, page);
  if (bilan.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (bilan.isError) return <ErreurLecture erreur={bilan.error} />;
  if (bilan.data.elements.length === 0) return <p>{t("inventaire.bilan.aucun")}</p>;
  return (
    <>
      <TableauBilan lignes={bilan.data.elements} unites={unites} />
      <Pagination page={bilan.data.page} totalPages={bilan.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Onglet « Bilan » (EF-35) : quantités entrées et utilisées sur la période, appariées avec leur valeur monétaire. */
export function PanneauBilan({ siteId, unites }: { readonly siteId: string; readonly unites: readonly Reference[] }) {
  const { t } = useTranslation();
  const [periode, setPeriode] = useState<Periode>({ du: "", au: "" });
  return (
    <>
      <p>{t("inventaire.bilan.explication")}</p>
      <ChoixPeriode periode={periode} onChanger={setPeriode} />
      <ListeBilan key={`${periode.du}|${periode.au}`} siteId={siteId} periode={periode} unites={unites} />
    </>
  );
}
