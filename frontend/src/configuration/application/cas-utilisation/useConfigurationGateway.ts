import { createContext, useContext } from "react";
import type { ConfigurationGateway } from "../port/ConfigurationGateway";

export const ContexteConfiguration = createContext<ConfigurationGateway | null>(null);

export function useConfigurationGateway(): ConfigurationGateway {
  const gateway = useContext(ContexteConfiguration);
  if (gateway === null) throw new Error("ContexteConfiguration absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
