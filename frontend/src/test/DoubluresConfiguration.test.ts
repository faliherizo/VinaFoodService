import { describe, expect, it } from "vitest";
import { ConfigurationMemoire } from "./ConfigurationMemoire";

const CHAMP = { code: "a", libelle: "A", type: "DATE", estObligatoire: false, longueurMaximale: "", minimum: "", maximum: "", catalogueId: "" };

describe("doublure de la configuration (mêmes refus que l'API)", () => {
  it("ouvre une version suivante après publication et ne touche qu'au formulaire visé", async () => {
    // Arrange
    const memoire = new ConfigurationMemoire();
    await memoire.creerFormulaire({ code: "a", libelleFr: "A", champs: [CHAMP] });
    await memoire.creerFormulaire({ code: "b", libelleFr: "B", champs: [CHAMP] });
    await memoire.redigerFormulaire("f-1", [CHAMP]);
    await memoire.publierFormulaire("f-1");

    // Act
    await memoire.redigerFormulaire("f-1", [{ ...CHAMP, catalogueId: "k" }]);

    // Assert
    expect(memoire.formulaires[0]?.versions.map((version) => version.numero)).toEqual([1, 2]);
    expect(memoire.formulaires[1]?.versions).toHaveLength(1);
    expect((await memoire.lireTableauDeBord()).estParDefaut).toBe(true);
  });

  it("refuse les saisies incomplètes et la publication par l'auteur", async () => {
    // Arrange
    const memoire = new ConfigurationMemoire();
    memoire.publicationRefusee = true;

    // Act
    const refus = await Promise.allSettled([memoire.creerFormulaire({ code: "", libelleFr: "", champs: [] }),
      memoire.publierFormulaire("f-1"), memoire.definirTableauDeBord([])]);

    // Assert
    expect(refus.map((resultat) => resultat.status)).toEqual(["rejected", "rejected", "rejected"]);
  });
});
