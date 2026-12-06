import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMouvements } from "../../application/cas-utilisation/useInventaire";
import type { Periode, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { ChoixPeriode } from "./ChoixPeriode";
import { ErreurLecture } from "./ErreurLecture";
import { TableauMouvements } from "./TableauMouvements";

function ListeMouvements({ siteId, periode, references }: { readonly siteId: string; readonly periode: Periode;
  readonly references: ReferencesInventaire }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const mouvements = useMouvements(siteId, periode, page);
  if (mouvements.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (mouvements.isError) return <ErreurLecture erreur={mouvements.error} />;
  if (mouvements.data.elements.length === 0) return <p>{t("inventaire.mouvements.aucun")}</p>;
  return (
    <>
      <TableauMouvements mouvements={mouvements.data.elements} references={references} />
      <Pagination page={mouvements.data.page} totalPages={mouvements.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Onglet « Mouvements » : le journal en ajout seul (réception, production, perte, transfert, ajustement), par période. */
export function PanneauMouvements({ siteId, references }: { readonly siteId: string; readonly references: ReferencesInventaire }) {
  const { t } = useTranslation();
  const [periode, setPeriode] = useState<Periode>({ du: "", au: "" });
  return (
    <>
      <p>{t("inventaire.mouvements.explication")}</p>
      <ChoixPeriode periode={periode} onChanger={setPeriode} />
      <ListeMouvements key={`${periode.du}|${periode.au}`} siteId={siteId} periode={periode} references={references} />
    </>
  );
}
