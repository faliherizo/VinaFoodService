import { createContext, useContext } from "react";
import type { RepriseGateway } from "../port/RepriseGateway";

export const ContexteReprise = createContext<RepriseGateway | null>(null);

export function useRepriseGateway(): RepriseGateway {
  const gateway = useContext(ContexteReprise);
  if (gateway === null) throw new Error("ContexteReprise absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
