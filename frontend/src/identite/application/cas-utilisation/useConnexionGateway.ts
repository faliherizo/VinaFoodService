import { createContext, useContext } from "react";
import type { ConnexionGateway } from "../port/ConnexionGateway";

export const ContexteConnexion = createContext<ConnexionGateway | null>(null);

export function useConnexionGateway(): ConnexionGateway {
  const gateway = useContext(ContexteConnexion);
  if (gateway === null) throw new Error("ContexteConnexion absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
