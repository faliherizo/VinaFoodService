import { createContext, useContext } from "react";
import type { AuditGateway } from "../port/AuditGateway";

export const ContexteAudit = createContext<AuditGateway | null>(null);

export function useAuditGateway(): AuditGateway {
  const gateway = useContext(ContexteAudit);
  if (gateway === null) throw new Error("ContexteAudit absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
