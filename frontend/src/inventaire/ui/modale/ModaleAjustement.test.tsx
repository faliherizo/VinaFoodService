import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { REFERENCES } from "../../../test/donneesInventaire";
import { rendreDansApplication } from "../../../test/rendu";
import { ModaleAjustement } from "./ModaleAjustement";

describe("ModaleAjustement", () => {
  it("n'enregistre rien quand aucune denrée n'est proposée", async () => {
    // Act
    rendreDansApplication(<ModaleAjustement siteId="s-camp" positions={[]} references={REFERENCES} onFermer={() => undefined} />);

    // Assert
    expect(await screen.findByRole("button", { name: "Enregistrer l'ajustement" })).toBeDisabled();
    expect(screen.getByLabelText("Unité")).toHaveValue("u-kg");
  });
});
