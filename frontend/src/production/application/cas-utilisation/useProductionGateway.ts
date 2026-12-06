import { createContext, useContext } from "react";
import type { ProductionGateway } from "../port/ProductionGateway";

export const ContexteProduction = createContext<ProductionGateway | null>(null);

export function useProductionGateway(): ProductionGateway {
  const gateway = useContext(ContexteProduction);
  if (gateway === null) throw new Error("ContexteProduction absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
