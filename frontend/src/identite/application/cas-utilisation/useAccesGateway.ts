import { createContext, useContext } from "react";
import type { AccesGateway } from "../port/AccesGateway";

export const ContexteAcces = createContext<AccesGateway | null>(null);

export function useAccesGateway(): AccesGateway {
  const gateway = useContext(ContexteAcces);
  if (gateway === null) throw new Error("ContexteAcces absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
