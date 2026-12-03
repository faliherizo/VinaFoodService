import { createContext, useContext } from "react";
import type { ConnexionLocaleGateway } from "../port/ConnexionLocaleGateway";

export const ContexteConnexionLocale = createContext<ConnexionLocaleGateway | null>(null);

export function useConnexionLocaleGateway(): ConnexionLocaleGateway {
  const gateway = useContext(ContexteConnexionLocale);
  if (gateway === null) throw new Error("ContexteConnexionLocale absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
