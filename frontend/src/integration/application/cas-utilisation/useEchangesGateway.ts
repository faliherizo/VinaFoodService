import { createContext, useContext } from "react";
import type { EchangesGateway } from "../port/EchangesGateway";

export const ContexteEchanges = createContext<EchangesGateway | null>(null);

export function useEchangesGateway(): EchangesGateway {
  const gateway = useContext(ContexteEchanges);
  if (gateway === null) throw new Error("ContexteEchanges absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
