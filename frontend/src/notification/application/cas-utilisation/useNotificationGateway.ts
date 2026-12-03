import { createContext, useContext } from "react";
import type { NotificationGateway } from "../port/NotificationGateway";

export const ContexteNotification = createContext<NotificationGateway | null>(null);

export function useNotificationGateway(): NotificationGateway {
  const gateway = useContext(ContexteNotification);
  if (gateway === null) throw new Error("ContexteNotification absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
