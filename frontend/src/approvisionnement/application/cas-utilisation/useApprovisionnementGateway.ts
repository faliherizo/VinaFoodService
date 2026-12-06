import { createContext, useContext } from "react";
import type { ApprovisionnementGateway } from "../port/ApprovisionnementGateway";

export const ContexteApprovisionnement = createContext<ApprovisionnementGateway | null>(null);

export function useApprovisionnementGateway(): ApprovisionnementGateway {
  const gateway = useContext(ContexteApprovisionnement);
  if (gateway === null) throw new Error("ContexteApprovisionnement absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
