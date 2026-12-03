import { createContext, useContext } from "react";
import type { PortabiliteGateway } from "../port/PortabiliteGateway";

export const ContextePortabilite = createContext<PortabiliteGateway | null>(null);

export function usePortabiliteGateway(): PortabiliteGateway {
  const gateway = useContext(ContextePortabilite);
  if (gateway === null) throw new Error("ContextePortabilite absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
