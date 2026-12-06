import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { usePositions } from "../../application/cas-utilisation/useInventaire";
import type { PositionDenree, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { ErreurLecture } from "./ErreurLecture";
import { TableauPositions } from "./TableauPositions";

interface Proprietes {
  readonly siteId: string;
  readonly references: ReferencesInventaire;
  readonly peutEcrire: boolean;
  /** « Ajuster avec un motif », parmi les denrées de la page affichée. */
  readonly onAjuster: (positions: readonly PositionDenree[]) => void;
  /** « Inscrire un lot » (VF-12), parmi les denrées de la page affichée ; absent : la commande n'est pas proposée. */
  readonly onInscrireLot?: (positions: readonly PositionDenree[]) => void;
}

/** Onglet « Par denrée » : théorique, dernière prise et son écart, valeur ; ajustement motivé avec `inventaire.ecrire`. */
export function PanneauPositions({ siteId, references, peutEcrire, onAjuster, onInscrireLot }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const positions = usePositions(siteId, page);
  if (positions.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (positions.isError) return <ErreurLecture erreur={positions.error} />;
  if (positions.data.elements.length === 0) return <p>{t("inventaire.positions.aucune")}</p>;
  return (
    <>
      <TableauPositions positions={positions.data.elements} unites={references.unites} />
      <Pagination page={positions.data.page} totalPages={positions.data.totalPages} onChanger={setPage} />
      {peutEcrire && (
        <div className="actions">
          <button type="button" onClick={() => onAjuster(positions.data.elements)}>{t("inventaire.ajustement.ouvrir")}</button>
          {onInscrireLot !== undefined && (
            <button type="button" onClick={() => onInscrireLot(positions.data.elements)}>{t("inventaire.lot.ouvrir")}</button>
          )}
        </div>
      )}
    </>
  );
}
