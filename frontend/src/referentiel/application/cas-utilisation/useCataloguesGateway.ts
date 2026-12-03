import { createContext, useContext } from "react";
import type { CataloguesGateway } from "../port/CataloguesGateway";

export const ContexteCatalogues = createContext<CataloguesGateway | null>(null);

export function useCataloguesGateway(): CataloguesGateway {
  const gateway = useContext(ContexteCatalogues);
  if (gateway === null) throw new Error("ContexteCatalogues absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
