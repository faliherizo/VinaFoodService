import { createContext, useContext } from "react";
import type { TarificationGateway } from "../port/TarificationGateway";

export const ContexteTarification = createContext<TarificationGateway | null>(null);

export function useTarificationGateway(): TarificationGateway {
  const gateway = useContext(ContexteTarification);
  if (gateway === null) throw new Error("ContexteTarification absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
