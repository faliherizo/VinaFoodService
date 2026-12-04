import { createContext, useContext } from "react";
import type { PrevisionPresencesGateway } from "../port/PresencesGateway";

export const ContextePresences = createContext<PrevisionPresencesGateway | null>(null);

export function usePresencesGateway(): PrevisionPresencesGateway {
  const gateway = useContext(ContextePresences);
  if (gateway === null) throw new Error("ContextePresences absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
