import { describe, expect, it } from "vitest";
import { alerteDoublure } from "../../../test/PilotageMemoire";
import { cheminAlerte, estActive, filtresDemandes, formeValeur, sansFiltre, versAdresseAlertes, versNombre } from "./alertes";

describe("règles des alertes", () => {
  it("lit les filtres connus de l'adresse et ignore les autres", () => {
    // Arrange
    const adresse = new URLSearchParams("site=s&type=SURPLUS&gravite=GRAVE&etat=VUE&page=3");

    // Act
    const demande = filtresDemandes((nom) => adresse.get(nom));

    // Assert
    expect(demande).toEqual({ filtres: { siteId: "s", type: "SURPLUS", gravite: "", etat: "VUE" }, page: 3 });
  });

  it("ramène une page absente ou illisible à la première", () => {
    // Act
    const demande = filtresDemandes((nom) => (nom === "page" ? "abc" : null));

    // Assert
    expect(demande).toEqual({ filtres: sansFiltre(), page: 1 });
  });

  it("n'écrit dans l'adresse que les filtres choisis et la page au-delà de la première", () => {
    // Act
    const adresse = versAdresseAlertes({ ...sansFiltre(), gravite: "CRITIQUE" }, 1);

    // Assert
    expect(adresse).toEqual({ gravite: "CRITIQUE" });
    expect(versAdresseAlertes(sansFiltre(), 2)).toEqual({ page: "2" });
  });

  it.each([
    ["LOTS", "/site/inventaire?site=s%2F1"],
    ["INVENTAIRE", "/site/inventaire?site=s%2F1"],
    ["REGISTRE_CONGELATION", "/site/registres?registre=congelation&siteId=s%2F1"],
    ["REGISTRE_SURPLUS", "/site/registres?registre=surplus&siteId=s%2F1"],
    ["RAPPORTS_PERTES", "/site/registres?registre=pertes&siteId=s%2F1"],
  ] as const)("mène l'écran %s au site de l'alerte", (ecran, chemin) => {
    // Act
    const lien = cheminAlerte(alerteDoublure({ ecran, siteId: "s/1" }));

    // Assert
    expect(lien).toBe(chemin);
  });

  it("tient une alerte traitée pour inactive", () => {
    // Act
    const actives = [alerteDoublure(), alerteDoublure({ etat: "VUE" }), alerteDoublure({ etat: "TRAITEE" })].map(estActive);

    // Assert
    expect(actives).toEqual([true, true, false]);
  });

  it.each([["12", 12], [" 2,5 ", 2.5], ["", null], ["beaucoup", null]] as const)("convertit « %s » en nombre", (texte, nombre) => {
    // Act
    const converti = versNombre(texte);

    // Assert
    expect(converti).toBe(nombre);
  });

  it.each([["2026-12-04", "date"], ["-12.5", "nombre"], ["KG", "texte"], [" ", "texte"]] as const)("reconnaît la forme de « %s »", (valeur, forme) => {
    // Act
    const reconnue = formeValeur(valeur);

    // Assert
    expect(reconnue).toBe(forme);
  });
});
