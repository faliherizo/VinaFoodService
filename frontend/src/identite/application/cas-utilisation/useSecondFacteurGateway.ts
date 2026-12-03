import { createContext, useContext } from "react";
import type { SecondFacteurGateway } from "../port/SecondFacteurGateway";

export const ContexteSecondFacteur = createContext<SecondFacteurGateway | null>(null);

export function useSecondFacteurGateway(): SecondFacteurGateway {
  const gateway = useContext(ContexteSecondFacteur);
  if (gateway === null) throw new Error("ContexteSecondFacteur absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
