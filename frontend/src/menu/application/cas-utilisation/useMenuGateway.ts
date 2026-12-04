import { createContext, useContext } from "react";
import type { MenuGateway } from "../port/MenuGateway";

export const ContexteMenu = createContext<MenuGateway | null>(null);

export function useMenuGateway(): MenuGateway {
  const gateway = useContext(ContexteMenu);
  if (gateway === null) throw new Error("ContexteMenu absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
