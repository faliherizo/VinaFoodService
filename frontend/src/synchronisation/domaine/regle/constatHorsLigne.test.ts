import { describe, expect, it } from "vitest";
import { PAQUET, PAQUET_AVIS } from "../../../test/donneesSynchronisation";
import { estLotValide, texteOuNul, valeursProposees } from "./constatHorsLigne";

describe("constatHorsLigne — proposition de l'avis et lot du fournisseur (VF-55)", () => {
  it("propose la quantité, la péremption et le lot annoncés pour un article à constater", () => {
    // Arrange
    const [farine] = PAQUET_AVIS.receptions[0]?.articles ?? [];

    // Act
    const valeurs = valeursProposees(farine);

    // Assert
    expect(valeurs).toEqual({ livree: "3", peremption: "2027-01-15", numeroLot: "L-2611" });
  });

  it.each([
    { cas: "un article déjà constaté", article: PAQUET_AVIS.receptions[0]?.articles[1] },
    { cas: "un article sans annonce", article: PAQUET.receptions[0]?.articles[0] },
    { cas: "aucun article", article: undefined },
  ])("ne propose rien pour $cas", ({ article }) => {
    // Act
    const valeurs = valeursProposees(article);

    // Assert
    expect(valeurs).toEqual({ livree: "", peremption: "", numeroLot: "" });
  });

  it("ne propose ni lot ni péremption que l'avis n'annonce pas", () => {
    // Arrange
    const article = { denreeId: "d", denreeNom: "Riz", format: "sac", commandee: 2, livree: null, annonce: { numeroAvis: "ASN-1",
      type: "MANQUANT", quantite: 0, lot: null, peremptionLe: null, codeSubstitut: null } };

    // Act
    const valeurs = valeursProposees(article);

    // Assert
    expect(valeurs).toEqual({ livree: "0", peremption: "", numeroLot: "" });
  });

  it.each([["", true], ["  L-2611 ", true], ["lot 12.a_b/3", true], ["L".repeat(40), true], ["L".repeat(41), false],
    ["#L-2611", false], ["-L", false], ["Lé-1", false]])("juge la forme du lot « %s » : %s", (texte, attendu) => {
    // Act
    const estValide = estLotValide(texte);

    // Assert
    expect(estValide).toBe(attendu);
  });

  it("envoie un texte vide comme absent et retire les espaces de bord", () => {
    // Act
    const envoyes = [texteOuNul("  "), texteOuNul(" L-1 ")];

    // Assert
    expect(envoyes).toEqual([null, "L-1"]);
  });
});
