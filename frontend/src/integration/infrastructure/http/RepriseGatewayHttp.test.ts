import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { RepriseGatewayHttp } from "./RepriseGatewayHttp";

const BASE = "/api/v1/integration/reprises";
const LOT_DTO = { id: "l/1", numero: 12, type: "denrees", activer: false, etat: "VALIDE_AVEC_ERREURS",
  lignes: { total: 2, aAppliquer: 1, inchangees: 0, appliquees: 0, rejetees: 1 }, deposeLe: "2026-12-03T10:00:00Z",
  applications: 0, version: 0 };

function page<T>(elements: readonly T[]) {
  return { elements, page: 1, taille: 10, total: elements.length, totalPages: 1 };
}

function gateway() {
  const http = new ClientHttpFactice({
    [`${BASE}/types`]: () => [{ type: "denrees", colonnes: [{ nomFr: "code", nomEn: "code", obligatoire: true }], cleNaturelle: "code", accepteDateOuverture: false }],
    [`${BASE}/types/denrees/gabarit`]: () => "code;nom",
    [`${BASE}/lots?page=2&taille=10`]: () => page([LOT_DTO]),
    [`${BASE}/lots/l%2F1`]: () => ({ ...LOT_DTO, appliqueLe: "2026-12-04T10:00:00Z", applications: 1, etat: "APPLIQUE" }),
    [`${BASE}/lots/l%2F1/lignes?page=1&taille=10`]: () => page([{ numero: 2, statut: "A_APPLIQUER", cle: "REP-1", erreurs: [] }]),
    [`${BASE}/lots/l%2F1/lignes?statut=REJETEE&page=1&taille=10`]: () => page([{ numero: 3, statut: "REJETEE", cle: "REP-2",
      erreurs: [{ colonne: "unite_principale", code: "catalogue.denree.unite-inconnue" }, { code: "integration.reprise.doublon" }] }]),
    [`DEPOT ${BASE}/lots?type=recettes&activer=true`]: () => LOT_DTO,
    [`DEPOT ${BASE}/lots?type=denrees&activer=false`]: () => LOT_DTO,
    [`DEPOT ${BASE}/lots?type=inventaire-ouverture&activer=false&dateOuverture=2026-11-28`]: () => ({ ...LOT_DTO,
      type: "inventaire-ouverture", dateOuverture: "2026-11-28" }),
    [`${BASE}/lots/l%2F1/application`]: () => ({ ...LOT_DTO, version: 1 }),
    [`${BASE}/lots/l%2F1/rapport.csv`]: () => "Ligne;Statut",
  });
  return { http, reprise: new RepriseGatewayHttp(http) };
}

describe("RepriseGatewayHttp", () => {
  it("lit les types et leurs colonnes", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const types = await reprise.listerTypes();

    // Assert
    expect(types).toEqual([{ type: "denrees", colonnes: [{ nomFr: "code", nomEn: "code", obligatoire: true }], cleNaturelle: "code", accepteDateOuverture: false }]);
  });

  it("télécharge le gabarit d'un type et le rapport d'un lot", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const fichiers = [await reprise.telechargerGabarit("denrees"), await reprise.telechargerRapport("l/1")];

    // Assert
    expect(await Promise.all(fichiers.map((fichier) => fichier.contenu.text()))).toEqual(["code;nom", "Ligne;Statut"]);
  });

  it("lit une page de lots ; un lot jamais appliqué n'a pas d'instant d'application", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const lots = await reprise.listerLots(2);

    // Assert
    expect(lots).toEqual({ elements: [{ ...LOT_DTO, appliqueLe: null, dateOuverture: null }], page: 1, totalPages: 1, total: 1 });
  });

  it("lit un lot appliqué", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const lot = await reprise.lireLot("l/1");

    // Assert
    expect(lot).toMatchObject({ etat: "APPLIQUE", appliqueLe: "2026-12-04T10:00:00Z", applications: 1 });
  });

  it("lit les lignes, toutes ou d'un statut ; une erreur sans colonne vise la ligne entière", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const [toutes, rejetees] = [await reprise.listerLignes("l/1", "", 1), await reprise.listerLignes("l/1", "REJETEE", 1)];

    // Assert
    expect(toutes.elements).toEqual([{ numero: 2, statut: "A_APPLIQUER", cle: "REP-1", erreurs: [] }]);
    expect(rejetees.elements[0]?.erreurs).toEqual([{ colonne: "unite_principale", code: "catalogue.denree.unite-inconnue" },
      { colonne: null, code: "integration.reprise.doublon" }]);
  });

  it("dépose le fichier tel quel en CSV, avec le type et l'option d'activation", async () => {
    // Arrange
    const { http, reprise } = gateway();

    // Act
    const lots = [await reprise.deposerLot({ type: "recettes", activer: true, dateOuverture: "", fichier: new Blob(["recette;type_plat"]) }),
      await reprise.deposerLot({ type: "denrees", activer: false, dateOuverture: "", fichier: new Blob(["code"]) })];

    // Assert
    expect(lots[0]?.numero).toBe(12);
    expect(http.appels[0]).toEqual({ chemin: `DEPOT ${BASE}/lots?type=recettes&activer=true`,
      corps: { typeMedia: "text/csv", texte: "recette;type_plat" } });
  });

  it("dépose la date d'ouverture saisie et la relit avec le lot (VF-64)", async () => {
    // Arrange
    const { reprise } = gateway();

    // Act
    const lot = await reprise.deposerLot({ type: "inventaire-ouverture", activer: false, dateOuverture: "2026-11-28",
      fichier: new Blob(["site"]) });

    // Assert
    expect(lot.dateOuverture).toBe("2026-11-28");
  });

  it("applique un lot sur la version lue", async () => {
    // Arrange
    const { http, reprise } = gateway();

    // Act
    const lot = await reprise.appliquerLot("l/1", 0);

    // Assert
    expect(lot.version).toBe(1);
    expect(http.appels).toEqual([{ chemin: `${BASE}/lots/l%2F1/application`, corps: undefined, version: 0 }]);
  });
});
