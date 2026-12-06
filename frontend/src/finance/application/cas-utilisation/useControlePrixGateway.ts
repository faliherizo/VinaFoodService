import { createContext, useContext } from "react";
import type { ControlePrixGateway } from "../port/ControlePrixGateway";

export const ContexteControlePrix = createContext<ControlePrixGateway | null>(null);

export function useControlePrixGateway(): ControlePrixGateway {
  const gateway = useContext(ContexteControlePrix);
  if (gateway === null) throw new Error("ContexteControlePrix absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
