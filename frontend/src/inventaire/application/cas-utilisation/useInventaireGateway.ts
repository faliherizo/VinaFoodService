import { createContext, useContext } from "react";
import type { InventaireGateway } from "../port/InventaireGateway";

export const ContexteInventaire = createContext<InventaireGateway | null>(null);

export function useInventaireGateway(): InventaireGateway {
  const gateway = useContext(ContexteInventaire);
  if (gateway === null) throw new Error("ContexteInventaire absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
