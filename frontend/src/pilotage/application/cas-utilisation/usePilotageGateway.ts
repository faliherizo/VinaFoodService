import { createContext, useContext } from "react";
import type { PilotageGateway } from "../port/PilotageGateway";

export const ContextePilotage = createContext<PilotageGateway | null>(null);

export function usePilotageGateway(): PilotageGateway {
  const gateway = useContext(ContextePilotage);
  if (gateway === null) throw new Error("ContextePilotage absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
