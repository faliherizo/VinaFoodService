import { createContext, useContext } from "react";
import type { CatalogueGateway } from "../port/CatalogueGateway";

export const ContexteCatalogue = createContext<CatalogueGateway | null>(null);

export function useCatalogueGateway(): CatalogueGateway {
  const gateway = useContext(ContexteCatalogue);
  if (gateway === null) throw new Error("ContexteCatalogue absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
