import { createContext, useContext } from "react";
import type { PlateformeGateway } from "../port/PlateformeGateway";

export const ContextePlateforme = createContext<PlateformeGateway | null>(null);

export function usePlateformeGateway(): PlateformeGateway {
  const gateway = useContext(ContextePlateforme);
  if (gateway === null) throw new Error("ContextePlateforme absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
