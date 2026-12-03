import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { NotificationGateway } from "../../application/port/NotificationGateway";
import type { Destinataires, PageNotifications } from "../../domaine/modele/Notification";

const RACINE = "/api/v1/notifications";
const TAILLE = 20;

export class NotificationGatewayHttp implements NotificationGateway {
  constructor(private readonly http: ClientHttp) {}

  lireDestinataires(): Promise<Destinataires> {
    return this.http.lire<Destinataires>(`${RACINE}/destinataires`);
  }

  async definirDestinataires(destinataires: Readonly<Record<string, readonly string[]>>): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/destinataires`, { destinataires });
  }

  listerNotifications(page: number): Promise<PageNotifications> {
    return this.http.lire<PageNotifications>(`${RACINE}?page=${String(page)}&taille=${String(TAILLE)}`);
  }
}
