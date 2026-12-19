import { describe, expect, it } from "vitest";
import { JOURNEE_REGISTRES, PAQUET, PAQUET_REGISTRES, registreLocal } from "../../../test/donneesSynchronisation";
import type { ChargeOperation } from "../modele/Synchronisation";
import { productionLue, resoudre, valeurLocale, valeurServeur } from "./synchronisation";

const REPAS = { siteId: "site-nord", jour: "2026-12-05", typeRepasId: "diner", recetteId: "pate" };
const PRODUCTION: ChargeOperation = { type: "PRODUCTION_REPAS", production: { ...REPAS, planifiee: 60, produite: 57, servie: 50,
  motifEcart: null, luLe: "2026-12-05T10:50:00Z" } };
const SURPLUS: ChargeOperation = { type: "SURPLUS_REPAS", surplus: { ...REPAS, portions: 8, lieuId: null, utiliserAuPlusTard: null } };
const CONGELATION: ChargeOperation = { type: "CONGELATION_SURPLUS", congelation: { siteId: "site-nord", surplusId: "surplus-1",
  portions: 10, congeleLe: null, dureeId: "p3m", lieuId: "lieu-cong", precision: null } };
const SORTIE: ChargeOperation = { type: "SORTIE_CONGELATION", sortie: { congelationId: "cong-1", portions: 4,
  luLe: "2026-12-05T11:00:00Z" } };
const LOT: ChargeOperation = { type: "INSCRIPTION_LOT", lot: { siteId: "site-nord", denreeId: "farine", quantite: 5, uniteId: "kg",
  peremption: null, numero: null, lieuId: null } };
const MAINTENANT = new Date("2026-12-05T13:00:00Z");

describe("synchronisation — valeurs des registres (VF-40)", () => {
  it.each([[PRODUCTION, 57], [SURPLUS, 8], [CONGELATION, 10], [SORTIE, 4], [LOT, 5]])("rend la valeur saisie de %#", (charge, valeur) => {
    // Act
    const locale = valeurLocale(registreLocal("op", charge));

    // Assert
    expect(locale).toBe(valeur);
  });

  it("rend les portions servies d'une production sans portions produites", () => {
    // Arrange
    const charge: ChargeOperation = { type: "PRODUCTION_REPAS", production: { ...REPAS, planifiee: 60, produite: null, servie: 50,
      motifEcart: null, luLe: null } };

    // Act
    const locale = valeurLocale(registreLocal("op", charge));

    // Assert
    expect(locale).toBe(50);
  });

  it("relit la production du serveur, puis les portions restantes au congélateur", () => {
    // Act
    const valeurs = [valeurServeur(registreLocal("a", PRODUCTION), PAQUET_REGISTRES),
      valeurServeur(registreLocal("b", SORTIE), PAQUET_REGISTRES)];

    // Assert
    expect(valeurs).toEqual([58, 10]);
  });

  it("rend les portions servies du serveur quand rien n'est produit, et rien pour un mets inconnu", () => {
    // Arrange
    const [premiere] = JOURNEE_REGISTRES.productions;
    const paquet = { ...PAQUET_REGISTRES, production: { ...JOURNEE_REGISTRES, productions: premiere === undefined ? []
      : [{ ...premiere, produite: null, servie: 41 }] } };
    const inconnu: ChargeOperation = { type: "PRODUCTION_REPAS", production: { ...REPAS, recetteId: "autre", planifiee: 1, produite: 1,
      servie: null, motifEcart: null, luLe: null } };

    // Act
    const valeurs = [valeurServeur(registreLocal("a", PRODUCTION), paquet), valeurServeur(registreLocal("b", inconnu), paquet)];

    // Assert
    expect(valeurs).toEqual([41, null]);
  });

  it.each([SURPLUS, CONGELATION, LOT])("ne relit aucune valeur du serveur pour une saisie qui ajoute (%#)", (charge) => {
    // Act
    const serveur = valeurServeur(registreLocal("a", charge), PAQUET_REGISTRES);

    // Assert
    expect(serveur).toBeNull();
  });

  it("ne relit rien sans registres téléchargés", () => {
    // Act
    const valeurs = [valeurServeur(registreLocal("a", PRODUCTION), PAQUET), valeurServeur(registreLocal("b", SORTIE), PAQUET),
      valeurServeur(registreLocal("c", PRODUCTION), null)];

    // Assert
    expect(valeurs).toEqual([null, null, null]);
  });

  it("rend la dernière saisie du serveur d'un mets comme version lue, absente pour un mets sans saisie", () => {
    // Act
    const lues = [productionLue(PAQUET_REGISTRES, REPAS), productionLue(PAQUET_REGISTRES, { typeRepasId: "souper", recetteId: "pate" }),
      productionLue(PAQUET, REPAS)];

    // Assert
    expect(lues).toEqual(["2026-12-05T10:50:00Z", null, null]);
  });
});

describe("synchronisation — résolution d'un conflit de registre (VF-40)", () => {
  it.each([[PRODUCTION, "production"], [SORTIE, "sortie"]] as const)("rejoue ma %s relue à l'instant du choix", (charge, champ) => {
    // Act
    const resolue = resoudre(registreLocal("op", charge, "CONFLIT"), "mienne", { cle: "op-2", paquet: PAQUET_REGISTRES, operations: [],
      maintenant: MAINTENANT });

    // Assert
    expect(resolue).toMatchObject({ id: "op-2", statut: "EN_ATTENTE", conflit: null,
      charge: { type: charge.type, [champ]: { luLe: MAINTENANT.toISOString() } } });
  });

  it.each([SURPLUS, CONGELATION, LOT])("rejoue telle quelle une saisie qui ajoute (%#)", (charge) => {
    // Act
    const resolue = resoudre(registreLocal("op", charge, "CONFLIT"), "mienne", { cle: "op-2", paquet: PAQUET_REGISTRES,
      operations: [], maintenant: MAINTENANT });

    // Assert
    expect(resolue?.charge).toEqual(charge);
  });
});
