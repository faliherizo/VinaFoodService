import { describe, expect, it } from "vitest";
import { versAttribution, versDemandeAttribution } from "./mappeurAcces";

describe("mappeurAcces", () => {
  it("conserve l'installation d'une attribution limitée", () => {
    // Act
    const attribution = versAttribution({ id: "a", roleId: "r", codeRole: "c", installationId: "i" });

    // Assert
    expect(attribution.installationId).toBe("i");
  });

  it("n'envoie ni rôle ni installation non choisis", () => {
    // Act
    const demande = versDemandeAttribution({ roleId: "", installationId: "" });

    // Assert
    expect(demande).toEqual({});
  });

  it("envoie le rôle et l'installation choisis", () => {
    // Act
    const demande = versDemandeAttribution({ roleId: "r", installationId: "i" });

    // Assert
    expect(demande).toEqual({ roleId: "r", installationId: "i" });
  });
});
