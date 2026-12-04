import { createContext, useContext } from "react";
import type { PrevisionGateway } from "../port/PrevisionGateway";

export const ContextePrevision = createContext<PrevisionGateway | null>(null);

export function usePrevisionGateway(): PrevisionGateway {
  const gateway = useContext(ContextePrevision);
  if (gateway === null) throw new Error("ContextePrevision absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
