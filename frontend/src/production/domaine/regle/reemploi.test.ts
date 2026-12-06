import { describe, expect, it } from "vitest";
import type { Reference, ReemploiSurplus } from "../modele/Production";
import { texteReemploi } from "./reemploi";

const SOUPER: Reference = { id: "r-souper", code: "SOUPER", libelles: { "fr-CA": "Souper", "en-CA": "Supper" }, estEnVigueur: true };
const BASE: ReemploiSurplus = { surplusId: "su", etat: "PROPOSE", date: "2026-12-08", jourCycle: 3, typeRepasId: "r-souper",
  congelerAvant: null };
const PREFIXE = "production.surplus.reemploiMenu";

describe("texte du réemploi proposé par le menu (VF-19, EF-48)", () => {
  it("écrit le repas daté d'un réemploi proposé ou accepté, et ses variantes sans date", () => {
    // Act
    const textes = [BASE, { ...BASE, etat: "ACCEPTE" as const }, { ...BASE, date: null }, { ...BASE, etat: "ACCEPTE" as const, date: null }]
      .map((reemploi) => texteReemploi(reemploi, [SOUPER], "fr-CA"));

    // Assert
    expect(textes).toEqual([
      { cle: `${PREFIXE}.propose`, valeurs: { date: "8 décembre 2026", repas: "Souper" } },
      { cle: `${PREFIXE}.accepte`, valeurs: { date: "8 décembre 2026", repas: "Souper" } },
      { cle: `${PREFIXE}.proposeSansDate`, valeurs: {} },
      { cle: `${PREFIXE}.accepteSansDate`, valeurs: {} },
    ]);
  });

  it("dit un refus, et l'absence de réemploi avec ou sans la date avant laquelle congeler", () => {
    // Act
    const textes = [{ ...BASE, etat: "REFUSE" as const }, { ...BASE, etat: "AUCUN" as const, date: null },
      { ...BASE, etat: "AUCUN" as const, date: null, congelerAvant: "2026-12-09" }].map((reemploi) => texteReemploi(reemploi, [], "en-CA"));

    // Assert
    expect(textes).toEqual([
      { cle: `${PREFIXE}.refuse`, valeurs: {} },
      { cle: `${PREFIXE}.aucun`, valeurs: {} },
      { cle: `${PREFIXE}.aucunCongeler`, valeurs: { date: "December 9, 2026" } },
    ]);
  });
});
