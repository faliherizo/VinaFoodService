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

  it("refuse un profil modifié sans nom ou sur une version dépassée, et publie la seule dernière version", async () => {
    // Arrange
    const memoire = new ConfigurationMemoire();
    const contenu = { nom: "Cuisine", priorite: 1, roles: ["r-chef"], indicateurs: ["COMMANDES_A_VALIDER"] };
    const autre = await memoire.creerProfil({ ...contenu, nom: "Direction", roles: ["r-direction"] });
    const profil = await memoire.creerProfil(contenu);
    await memoire.creerFormulaire({ code: "a", libelleFr: "A", champs: [CHAMP] });
    await memoire.creerFormulaire({ code: "b", libelleFr: "B", champs: [CHAMP] });
    await memoire.publierFormulaire("f-3");
    await memoire.redigerFormulaire("f-3", [CHAMP]);
    await memoire.publierFormulaire("f-3");

    // Act
    const refus = await Promise.allSettled([memoire.modifierProfil(profil, { ...contenu, nom: " " }, 0),
      memoire.modifierProfil(profil, contenu, 4), memoire.modifierProfil(profil, { ...contenu, priorite: 2 }, 0)]);

    // Assert
    expect(refus.map((resultat) => resultat.status)).toEqual(["rejected", "rejected", "fulfilled"]);
    expect(memoire.profils.map(({ id, priorite, version }) => ({ id, priorite, version }))).toEqual([{ id: autre, priorite: 1, version: 0 },
      { id: profil, priorite: 2, version: 1 }]);
    expect(memoire.formulaires[0]?.versions.map((version) => version.publiePar)).toEqual(["autre", "autre"]);
    expect(memoire.formulaires[1]?.versions[0]?.publiePar).toBeNull();
  });
});
