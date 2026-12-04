import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PartenaireGatewayHttp } from "./PartenaireGatewayHttp";

const PARTENAIRES = "/api/v1/organisations-partenaires";
const AFFECTATIONS = `${PARTENAIRES}/p%2F1/affectations`;

function gateway() {
  const http = new ClientHttpFactice({
    [PARTENAIRES]: (corps?: unknown) => (corps === undefined
      ? [{ id: "p/1", code: "CUISINE", nom: "Cuisine", nature: "PRESTATAIRE" }] : { id: "p-2" }),
    [AFFECTATIONS]: (corps?: unknown) => (corps === undefined
      ? [{ id: "a/1", installationId: "i", debut: "2026-01-01", fin: "2027-01-01", etat: "EN_COURS", estOuverte: false }] : { id: "a-2" }),
    [`${AFFECTATIONS}/a%2F1/fin`]: () => undefined,
  });
  return { http, partenaires: new PartenaireGatewayHttp(http) };
}

describe("PartenaireGatewayHttp", () => {
  it("lit les partenaires et en inscrit un", async () => {
    // Arrange
    const { http, partenaires } = gateway();

    // Act
    const resultat = [await partenaires.listerPartenaires(),
      await partenaires.inscrirePartenaire({ code: "DENREES", nom: "Denrées", nature: "FOURNISSEUR", numeroExterne: "" })];

    // Assert
    expect(resultat).toEqual([[{ id: "p/1", code: "CUISINE", nom: "Cuisine", nature: "PRESTATAIRE", numeroExterne: null }], "p-2"]);
    expect(http.appels.at(-1)).toEqual({ chemin: PARTENAIRES, corps: { code: "DENREES", nom: "Denrées", nature: "FOURNISSEUR" } });
  });

  it("lit les affectations d'un partenaire et en crée une", async () => {
    // Arrange
    const { http, partenaires } = gateway();

    // Act
    const resultat = [await partenaires.listerAffectations("p/1"),
      await partenaires.affecter("p/1", { installationId: "i", debut: "2026-01-01", fin: "" })];

    // Assert
    expect(resultat).toEqual([[{ id: "a/1", installationId: "i", debut: "2026-01-01", fin: "2027-01-01", etat: "EN_COURS", estOuverte: false }], "a-2"]);
    expect(http.appels.at(-1)).toEqual({ chemin: AFFECTATIONS, corps: { installationId: "i", debut: "2026-01-01" } });
  });

  it("termine une affectation à la date donnée", async () => {
    // Arrange
    const { http, partenaires } = gateway();

    // Act
    await partenaires.terminerAffectation("p/1", "a/1", "2026-06-01");

    // Assert
    expect(http.appels).toEqual([{ chemin: `${AFFECTATIONS}/a%2F1/fin`, corps: { date: "2026-06-01" } }]);
  });
});
