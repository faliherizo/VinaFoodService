import { useState } from "react";
import { correspond, decouper } from "../../domaine/regle/pagination";

/** État d'une liste complète (référentiel borné) filtrée et paginée côté client : dix éléments par page. */
export interface ListePaginee<T> {
  readonly visibles: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly filtre: string;
  readonly changerPage: (page: number) => void;
  readonly filtrer: (filtre: string) => void;
}

/** Le filtre porte sur le texte rendu par `texte` ; changer de filtre ramène à la première page. */
export function useListePaginee<T>(elements: readonly T[], texte: (element: T) => string): ListePaginee<T> {
  const [page, setPage] = useState(1);
  const [filtre, setFiltre] = useState("");
  const decoupe = decouper(elements.filter((element) => correspond(texte(element), filtre)), page);
  return { ...decoupe, filtre, changerPage: setPage, filtrer: (nouveau) => { setFiltre(nouveau); setPage(1); } };
}
