import { createContext, useContext } from "react";
import type { RetentionGateway } from "../port/RetentionGateway";

export const ContexteRetention = createContext<RetentionGateway | null>(null);

export function useRetentionGateway(): RetentionGateway {
  const gateway = useContext(ContexteRetention);
  if (gateway === null) throw new Error("ContexteRetention absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
