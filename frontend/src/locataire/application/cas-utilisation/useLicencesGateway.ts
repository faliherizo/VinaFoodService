import { createContext, useContext } from "react";
import type { LicencesGateway } from "../port/LicencesGateway";

export const ContexteLicences = createContext<LicencesGateway | null>(null);

export function useLicencesGateway(): LicencesGateway {
  const gateway = useContext(ContexteLicences);
  if (gateway === null) throw new Error("ContexteLicences absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
