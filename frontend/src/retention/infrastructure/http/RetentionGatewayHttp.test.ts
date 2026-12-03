import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { RetentionGatewayHttp } from "./RetentionGatewayHttp";

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/retention/politique": (corps) => (corps === undefined ? { durees: { NOTIFICATIONS: 90 }, archivages: {}, categories: [],
      archivageMinimum: 30, archivageMaximum: 36500 } : undefined),
    "/api/v1/retention/purges?page=2&taille=20": () => ({ elements: [], page: 2, totalPages: 2, total: 21 }),
    "/api/v1/retention/dispositions?page=1&taille=20": () => ({ elements: [], page: 1, totalPages: 0, total: 0 }),
    "/api/v1/retention/dispositions": () => ({ id: "dis-1" }),
    "/api/v1/retention/dispositions/dis%2F1/approbation": () => ({ volume: 4 }),
    "/api/v1/retention/archives?page=1&taille=20&categorie=EVENEMENTS_SECURITE": () => ({ elements: [], page: 1, totalPages: 0, total: 3 }),
    "/api/v1/retention/archives?page=1&taille=20": () => ({ elements: [], page: 1, totalPages: 0, total: 5 }),
    "/api/v1/retention/archives/doc%2F1": () => ({ document: { id: "doc/1" }, contenu: "{}" }),
  });
  return { http, retention: new RetentionGatewayHttp(http) };
}

describe("RetentionGatewayHttp", () => {
  it("lit et enregistre les durées actives et d'archivage, puis lit une page du registre", async () => {
    // Arrange
    const { http, retention } = gateway();

    // Act
    const [durees, , purges] = await Promise.all([retention.lireDurees(), retention.definirDurees({ NOTIFICATIONS: 30 },
      { NOTIFICATIONS: 90 }), retention.listerPurges(2)]);

    // Assert
    expect(durees.durees).toEqual({ NOTIFICATIONS: 90 });
    expect(purges.total).toBe(21);
    expect(http.appels.find((appel) => appel.corps !== undefined)?.corps).toEqual({ durees: { NOTIFICATIONS: 30 },
      archivages: { NOTIFICATIONS: 90 } });
  });

  it("demande et approuve une disposition, puis liste les demandes", async () => {
    // Arrange
    const { http, retention } = gateway();

    // Act
    const id = await retention.demanderDisposition("EVENEMENTS_SECURITE");

    // Assert
    expect(id).toBe("dis-1");
    expect(http.appels.at(-1)?.corps).toEqual({ categorie: "EVENEMENTS_SECURITE" });
    expect(await retention.approuverDisposition("dis/1")).toBe(4);
    expect((await retention.listerDispositions(1)).total).toBe(0);
  });

  it("lit l'archive, filtrée ou non, et le contenu d'un document", async () => {
    // Arrange
    const { retention } = gateway();

    // Act
    const filtree = await retention.listerArchives("EVENEMENTS_SECURITE", 1);

    // Assert
    expect(filtree.total).toBe(3);
    expect((await retention.listerArchives("", 1)).total).toBe(5);
    expect((await retention.consulterArchive("doc/1")).contenu).toBe("{}");
  });
});
