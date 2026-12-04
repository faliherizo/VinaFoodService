import { createContext, useContext } from "react";
import type { PartenaireGateway } from "../port/PartenaireGateway";

export const ContextePartenaires = createContext<PartenaireGateway | null>(null);

export function usePartenaireGateway(): PartenaireGateway {
  const gateway = useContext(ContextePartenaires);
  if (gateway === null) throw new Error("ContextePartenaires absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
