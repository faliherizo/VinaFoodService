import { createContext, useContext } from "react";
import type { ConnecteurFinancierGateway } from "../port/ConnecteurFinancierGateway";

export const ContexteConnecteurFinancier = createContext<ConnecteurFinancierGateway | null>(null);

export function useConnecteurFinancierGateway(): ConnecteurFinancierGateway {
  const gateway = useContext(ContexteConnecteurFinancier);
  if (gateway === null) throw new Error("ContexteConnecteurFinancier absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
