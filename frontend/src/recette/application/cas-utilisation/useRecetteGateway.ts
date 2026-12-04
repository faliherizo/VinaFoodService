import { createContext, useContext } from "react";
import type { RecetteGateway } from "../port/RecetteGateway";

export const ContexteRecette = createContext<RecetteGateway | null>(null);

export function useRecetteGateway(): RecetteGateway {
  const gateway = useContext(ContexteRecette);
  if (gateway === null) throw new Error("ContexteRecette absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
