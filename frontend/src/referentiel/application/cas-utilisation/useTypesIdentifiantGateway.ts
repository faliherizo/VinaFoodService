import { createContext, useContext } from "react";
import type { TypesIdentifiantGateway } from "../port/TypesIdentifiantGateway";

export const ContexteTypesIdentifiant = createContext<TypesIdentifiantGateway | null>(null);

export function useTypesIdentifiantGateway(): TypesIdentifiantGateway {
  const gateway = useContext(ContexteTypesIdentifiant);
  if (gateway === null) throw new Error("ContexteTypesIdentifiant absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
