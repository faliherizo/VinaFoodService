import type { Destinataires, PageNotifications } from "../../domaine/modele/Notification";

/** Destinataires des notifications du tenant et boîte d'envoi (MT-08 a). */
export interface NotificationGateway {
  lireDestinataires(): Promise<Destinataires>;
  definirDestinataires(destinataires: Readonly<Record<string, readonly string[]>>): Promise<void>;
  listerNotifications(page: number): Promise<PageNotifications>;
}
