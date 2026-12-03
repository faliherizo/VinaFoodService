import type { NotificationGateway } from "../notification/application/port/NotificationGateway";
import type { Destinataires, NotificationEnvoi, PageNotifications } from "../notification/domaine/modele/Notification";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const TYPES = ["ALERTE_PORTEUR", "MESSAGE_EN_EXCEPTION"];
const REFUS = new ErreurApi(403, "commun.securite.acces-refuse", []);

/** Doublure des notifications : destinataires et boîte fixés par le test, mêmes refus par champ que l'API. */
export class NotificationMemoire implements NotificationGateway {
  designes: Record<string, readonly string[]> = {};
  notifications: NotificationEnvoi[] = [];
  /** Simule un utilisateur sans la permission notification.administrer. */
  estRefuse = false;

  lireDestinataires(): Promise<Destinataires> {
    if (this.estRefuse) return Promise.reject(REFUS);
    return Promise.resolve({ destinataires: { ...this.designes }, types: TYPES });
  }

  definirDestinataires(destinataires: Readonly<Record<string, readonly string[]>>): Promise<void> {
    const invalide = Object.entries(destinataires).find(([, adresses]) => adresses.some((adresse) => !adresse.includes("@")));
    if (invalide !== undefined) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: `destinataires.${invalide[0]}`,
        code: "notification.adresse-invalide" }]));
    }
    this.designes = Object.fromEntries(Object.entries(destinataires).filter(([, adresses]) => adresses.length > 0));
    return Promise.resolve();
  }

  listerNotifications(page: number): Promise<PageNotifications> {
    if (this.estRefuse) return Promise.reject(REFUS);
    return Promise.resolve({ elements: this.notifications.slice((page - 1) * 20, page * 20), page,
      totalPages: Math.ceil(this.notifications.length / 20), total: this.notifications.length });
  }
}
