import { createContext, useContext } from "react";
import type { FinanceGateway } from "../port/FinanceGateway";

export const ContexteFinance = createContext<FinanceGateway | null>(null);

export function useFinanceGateway(): FinanceGateway {
  const gateway = useContext(ContexteFinance);
  if (gateway === null) throw new Error("ContexteFinance absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
