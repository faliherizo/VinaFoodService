import { createContext, useContext } from "react";
import type { BudgetsGateway } from "../port/BudgetsGateway";

export const ContexteBudgets = createContext<BudgetsGateway | null>(null);

export function useBudgetsGateway(): BudgetsGateway {
  const gateway = useContext(ContexteBudgets);
  if (gateway === null) throw new Error("ContexteBudgets absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
