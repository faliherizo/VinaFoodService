import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { NotificationGatewayHttp } from "./NotificationGatewayHttp";

describe("NotificationGatewayHttp", () => {
  it("lit et enregistre les destinataires, puis lit une page de la boîte d'envoi", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/notifications/destinataires": (corps) => (corps === undefined
        ? { destinataires: { ALERTE_PORTEUR: ["vinafood@exemple.ca"] }, types: ["ALERTE_PORTEUR"] } : undefined),
      "/api/v1/notifications?page=2&taille=20": () => ({ elements: [], page: 2, totalPages: 2, total: 21 }),
    });
    const notifications = new NotificationGatewayHttp(http);

    // Act
    const [destinataires, , boite] = await Promise.all([notifications.lireDestinataires(),
      notifications.definirDestinataires({ MESSAGE_EN_EXCEPTION: ["echanges@exemple.ca"] }), notifications.listerNotifications(2)]);

    // Assert
    expect(destinataires.destinataires).toEqual({ ALERTE_PORTEUR: ["vinafood@exemple.ca"] });
    expect(boite.total).toBe(21);
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ destinataires: { MESSAGE_EN_EXCEPTION: ["echanges@exemple.ca"] } });
  });
});
