import { createContext, useContext } from "react";
import type { IncidentGateway } from "../port/IncidentGateway";

export const ContexteIncident = createContext<IncidentGateway | null>(null);

export function useIncidentGateway(): IncidentGateway {
  const gateway = useContext(ContexteIncident);
  if (gateway === null) throw new Error("ContexteIncident absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
