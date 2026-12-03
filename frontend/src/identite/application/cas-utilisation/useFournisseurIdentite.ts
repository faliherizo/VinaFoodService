import { createContext, useContext } from "react";
import type { FournisseurIdentite } from "../port/FournisseurIdentite";

export const ContexteFournisseurIdentite = createContext<FournisseurIdentite | null>(null);

export function useFournisseurIdentite(): FournisseurIdentite {
  const fournisseur = useContext(ContexteFournisseurIdentite);
  if (fournisseur === null) throw new Error("ContexteFournisseurIdentite absent : composer l'application avec ses fournisseurs.");
  return fournisseur;
}
