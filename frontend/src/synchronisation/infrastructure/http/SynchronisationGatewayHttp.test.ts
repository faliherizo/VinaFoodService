import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import {
  compteLocal, constatLocal, PAQUET, PAQUET_AVIS, PAQUET_REGISTRES, registreLocal,
} from "../../../test/donneesSynchronisation";
import { SynchronisationGatewayHttp } from "./SynchronisationGatewayHttp";

const RESULTAT = { operationId: "a", statut: "APPLIQUEE", code: null, version: 4, conflit: null };

function gateway(statut = "APPLIQUEE") {
  const http = new ClientHttpFactice({
    "/api/v1/synchronisation/sites": () => [{ id: "site-nord", nom: "Camp Nord", autre: "ignoré" }],
    "/api/v1/synchronisation/sites/site%2Fnord/paquet": () => ({ ...PAQUET, extra: true }),
    "/api/v1/synchronisation/sites/site-nord/paquet": () => PAQUET_REGISTRES,
    "/api/v1/synchronisation/sites/site-sans-lieux/paquet": () => ({ ...PAQUET, lieux: null }),
    "/api/v1/synchronisation/sites/site-avis/paquet": () => PAQUET_AVIS,
    "/api/v1/synchronisation/sites/site-ancien/paquet": () => ({ ...PAQUET, receptions: PAQUET.receptions.map((reception) => ({
      ...reception, articles: reception.articles.map((article) => ({ ...article, annonce: undefined })) })) }),
    "/api/v1/synchronisation/lots": () => ({ resultats: [{ ...RESULTAT, statut }] }),
  });
  return { http, synchronisation: new SynchronisationGatewayHttp(http) };
}

describe("SynchronisationGatewayHttp", () => {
  it("lit les sites synchronisables", async () => {
    // Arrange
    const { synchronisation } = gateway();

    // Act
    const sites = await synchronisation.sites();

    // Assert
    expect(sites).toEqual([{ id: "site-nord", nom: "Camp Nord" }]);
  });

  it("télécharge les données d'un site, identifiant encodé", async () => {
    // Arrange
    const { synchronisation } = gateway();

    // Act
    const paquet = await synchronisation.telechargerPaquet("site/nord");

    // Assert
    expect(paquet).toEqual(PAQUET);
  });

  it("lit ce que l'avis annonce par article, absent d'un serveur antérieur à VF-55 (VF-55)", async () => {
    // Arrange
    const { synchronisation } = gateway();

    // Act
    const paquets = [await synchronisation.telechargerPaquet("site-avis"), await synchronisation.telechargerPaquet("site-ancien")];

    // Assert
    expect(paquets[0]).toEqual(PAQUET_AVIS);
    expect(paquets[1]).toEqual(PAQUET);
  });

  it("envoie chaque saisie avec sa clé, son type, son instant et son contenu", async () => {
    // Arrange
    const { http, synchronisation } = gateway();
    const compte = compteLocal("b");
    const constat = constatLocal("a");

    // Act
    await synchronisation.envoyerLot([constat, compte]);

    // Assert
    expect(http.appels[0]?.corps).toEqual({ operations: [
      { operationId: "a", type: "CONSTAT_RECEPTION", saisieLe: constat.saisieLe,
        constat: constat.charge.type === "CONSTAT_RECEPTION" ? constat.charge.constat : null },
      { operationId: "b", type: "COMPTE_INVENTAIRE", saisieLe: compte.saisieLe,
        compte: compte.charge.type === "COMPTE_INVENTAIRE" ? compte.charge.compte : null }] });
  });

  it.each([["DOUBLON", "DOUBLON"], ["CONFLIT", "CONFLIT"], ["INCONNU", "REFUSEE"]])(
    "rend le statut %s du serveur comme %s", async (statut, attendu) => {
      // Arrange
      const { synchronisation } = gateway(statut);

      // Act
      const resultats = await synchronisation.envoyerLot([constatLocal("a")]);

      // Assert
      expect(resultats).toEqual([{ ...RESULTAT, statut: attendu }]);
    });

  it("télécharge les registres de production, de congélation et des lots ; sans lieux, une liste vide", async () => {
    // Arrange
    const { synchronisation } = gateway();

    // Act
    const paquets = [await synchronisation.telechargerPaquet("site-nord"), await synchronisation.telechargerPaquet("site-sans-lieux")];

    // Assert
    expect(paquets[0]).toEqual(PAQUET_REGISTRES);
    expect(paquets[1]?.lieux).toEqual([]);
  });

  it("envoie une saisie de registre sous le champ de son type", async () => {
    // Arrange
    const { http, synchronisation } = gateway();
    const sortie = registreLocal("c", { type: "SORTIE_CONGELATION", sortie: { congelationId: "cong-1", portions: 4, luLe: null } });

    // Act
    await synchronisation.envoyerLot([sortie]);

    // Assert
    expect(http.appels[0]?.corps).toEqual({ operations: [{ operationId: "c", type: "SORTIE_CONGELATION", saisieLe: sortie.saisieLe,
      sortie: { congelationId: "cong-1", portions: 4, luLe: null } }] });
  });
});
