import { useId, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { TAILLE_PAGE } from "../../domaine/regle/pagination";
import { Pagination } from "./Pagination";
import type { ListePaginee } from "./useListePaginee";

interface Proprietes {
  readonly liste: ListePaginee<unknown>;
  /** Nombre total d'éléments avant filtre : le champ de filtre n'est proposé qu'au-delà d'une page. */
  readonly total: number;
  readonly children: ReactNode;
}

/**
 * Liste référentielle filtrée et paginée (dix par page) : champ de filtre libellé et pagination proposés seulement quand la liste
 * dépasse une page ; aucun résultat : message explicite plutôt qu'un tableau vide.
 */
export function NavigationListe({ liste, total, children }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const estLongue = total > TAILLE_PAGE;
  return (
    <>
      {estLongue && (
        <div className="champ">
          <label htmlFor={id}>{t("commun.liste.filtrer")}</label>
          <input id={id} type="search" value={liste.filtre} onChange={(evenement) => liste.filtrer(evenement.currentTarget.value)} />
        </div>
      )}
      {liste.visibles.length === 0 ? <p>{t("commun.liste.aucunResultat")}</p> : children}
      {liste.totalPages > 1 && <Pagination page={liste.page} totalPages={liste.totalPages} onChanger={liste.changerPage} />}
    </>
  );
}
