import { createContext, useContext } from "react";
import type { ConnexionAnnuaireGateway } from "../port/ConnexionAnnuaireGateway";

export const ContexteConnexionAnnuaire = createContext<ConnexionAnnuaireGateway | null>(null);

export function useConnexionAnnuaireGateway(): ConnexionAnnuaireGateway {
  const gateway = useContext(ContexteConnexionAnnuaire);
  if (gateway === null) throw new Error("ContexteConnexionAnnuaire absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
