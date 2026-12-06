import { createContext, useContext } from "react";
import type { TraiteurGateway } from "../port/TraiteurGateway";

export const ContexteTraiteur = createContext<TraiteurGateway | null>(null);

export function useTraiteurGateway(): TraiteurGateway {
  const gateway = useContext(ContexteTraiteur);
  if (gateway === null) throw new Error("ContexteTraiteur absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
