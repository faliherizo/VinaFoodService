import { describe, expect, it } from "vitest";
import type { DonneesComptables, ReferencesBudgets } from "../modele/Budgets";
import { fraicheurComptable, maximum, partDu, repartir, sensEcart, sommeSaisie, versCsv } from "./budgets";

function references(derniereEcriture: string | null, donneesComptables: DonneesComptables): ReferencesBudgets {
  return { exerciceCourant: 2026, aujourdhui: "2026-12-06", semaineCourante: "2026-W49", porteeLimitee: false, sites: [], prestataires: [],
    frequences: [], parametres: { seuilAvertissement: 5, seuilCritique: 10, version: 0 }, derniereEcriture, donneesComptables };
}

describe("règles des budgets", () => {
  it.each([
    [null, "aucun"],
    [4.3, "hausse"],
    [-2.1, "baisse"],
    [0, "nul"],
  ] as const)("donne le sens de l'écart %s", (ecart, attendu) => {
    // Arrange
    const valeur: number | null = ecart;

    // Act
    const sens = sensEcart(valeur);

    // Assert
    expect(sens).toBe(attendu);
  });

  it("répartit un montant annuel en douze mois au cent, le dernier mois prenant le reste", () => {
    // Arrange
    const annuel = " 1000,05 ";

    // Act
    const mois = repartir(annuel);

    // Assert
    expect(mois).toHaveLength(12);
    expect(mois?.slice(0, 11).every((montant) => montant === "83.33")).toBe(true);
    expect(mois?.[11]).toBe("83.42");
    expect(mois?.reduce((total, montant) => total + Number(montant), 0)).toBeCloseTo(1000.05, 2);
  });

  it.each(["", "  ", "abc", "-12"])("ne propose aucune répartition pour « %s »", (annuel) => {
    // Arrange
    const saisie = annuel;

    // Act
    const mois = repartir(saisie);

    // Assert
    expect(mois).toBeNull();
  });

  it("additionne les montants saisis, virgule décimale comprise, arrondis au cent", () => {
    // Arrange
    const montants = ["10,10", " 20.2 ", "0.006"];

    // Act
    const total = sommeSaisie(montants);

    // Assert
    expect(total).toBe(30.31);
  });

  it.each([[["10", ""]], [["10", "x"]]])("ne totalise pas une saisie incomplète ou illisible %j", (montants) => {
    // Arrange
    const saisie: readonly string[] = montants;

    // Act
    const total = sommeSaisie(saisie);

    // Assert
    expect(total).toBeNull();
  });

  it("donne la part d'un montant dans un total, nulle sans total", () => {
    // Arrange
    const couples = [[276, 1200], [50, 0], [50, -10]] as const;

    // Act
    const parts = couples.map(([montant, total]) => partDu(montant, total));

    // Assert
    expect(parts).toEqual([23, 0, 0]);
  });

  it("donne la plus grande valeur d'une série, jamais moins de 1", () => {
    // Arrange
    const series = [[3, 70, 12], [], [0, 0.5]];

    // Act
    const maxima = series.map(maximum);

    // Assert
    expect(maxima).toEqual([70, 1, 1]);
  });

  it("écrit un CSV RFC 4180 : nombres tels quels, textes protégés et neutralisés", () => {
    // Arrange
    const lignes = [["Site", "Budget"], ["Camp \"Lac\", nord", 120000], ["=SOMME(A1)", -5], ["+1", "@x"], ["a;b", "ligne\nsuivante"]];

    // Act
    const csv = versCsv(lignes);

    // Assert
    expect(csv.split("\r\n")).toEqual([
      "Site,Budget",
      "\"Camp \"\"Lac\"\", nord\",120000",
      "'=SOMME(A1),-5",
      "'+1,'@x",
      "\"a;b\",\"ligne\nsuivante\"",
    ]);
  });

  it("tire la fraîcheur du connecteur actif, sinon du journal, et ne rapporte l'échec que s'il suit le dernier chargement", () => {
    // Arrange
    const charge = "2026-11-25T05:00:00Z";
    const echec = "2026-11-26T05:00:00Z";
    const cas = [
      references("2026-12-02", { connecteurActif: true, dernierChargement: charge, dernierEchec: echec, enRetard: true }),
      references("2026-12-02", { connecteurActif: true, dernierChargement: charge, dernierEchec: null, enRetard: false }),
      references("2026-12-02", { connecteurActif: false, dernierChargement: charge, dernierEchec: echec, enRetard: true }),
      references(null, { connecteurActif: true, dernierChargement: null, dernierEchec: echec, enRetard: true }),
      references(null, { connecteurActif: true, dernierChargement: null, dernierEchec: null, enRetard: true }),
    ];

    // Act
    const fraicheurs = cas.map(fraicheurComptable);

    // Assert
    expect(fraicheurs).toEqual([{ jour: "2026-11-25", echec: "2026-11-26" }, { jour: "2026-11-25", echec: null },
      { jour: "2026-12-02", echec: null }, { jour: null, echec: "2026-11-26" }, { jour: null, echec: null }]);
  });
});
