import { createContext, useContext } from "react";
import type { CoutGateway } from "../port/CoutGateway";

export const ContexteCout = createContext<CoutGateway | null>(null);

export function useCoutGateway(): CoutGateway {
  const gateway = useContext(ContexteCout);
  if (gateway === null) throw new Error("ContexteCout absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
