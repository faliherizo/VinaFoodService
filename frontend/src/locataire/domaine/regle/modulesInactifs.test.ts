import { describe, expect, it } from "vitest";
import { modulesInactifs } from "./modulesInactifs";

const module = (code: string, estSocle = false) => ({ code, estSocle, estActif: true, dependances: [] });

describe("modulesInactifs", () => {
  it("désactive les modules décochés hors socle, jamais un module du socle", () => {
    // Arrange
    const modules = [module("laboratoire"), module("notification"), module("identite", true)];

    // Act
    const inactifs = modulesInactifs(modules, ["notification"]);

    // Assert
    expect(inactifs).toEqual(["laboratoire"]);
  });
});
