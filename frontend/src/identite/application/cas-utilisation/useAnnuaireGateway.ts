import { createContext, useContext } from "react";
import type { AnnuaireGateway } from "../port/AnnuaireGateway";

export const ContexteAnnuaire = createContext<AnnuaireGateway | null>(null);

export function useAnnuaireGateway(): AnnuaireGateway {
  const gateway = useContext(ContexteAnnuaire);
  if (gateway === null) throw new Error("ContexteAnnuaire absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
