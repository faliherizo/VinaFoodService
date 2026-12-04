import { createContext, useContext } from "react";
import type { FederationGateway } from "../port/FederationGateway";

export const ContexteFederation = createContext<FederationGateway | null>(null);

export function useFederationGateway(): FederationGateway {
  const gateway = useContext(ContexteFederation);
  if (gateway === null) throw new Error("ContexteFederation absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
