import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { rendreRoute } from "../../../test/rendu";

const ENREGISTRER = "Enregistrer la fin de session";
const DUREE_ABSOLUE = "Durée absolue de session (minutes, facultative)";

async function section(acces = new AccesMemoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/administration/acces", { acces });
  const zone = (await screen.findByRole("heading", { name: "Fin de session" }, { timeout: 5000 })).closest("section") ?? document.body;
  const champ = await within(zone).findByLabelText("Délai d'inactivité (minutes)");
  const duree = within(zone).getByLabelText(DUREE_ABSOLUE);
  return { acces, utilisateur, zone, champ, duree, ...rendu };
}

function accesAvecDureeAbsolue(minutes: number): AccesMemoire {
  const acces = new AccesMemoire();
  acces.dureeAbsolueMinutes = minutes;
  return acces;
}

describe("Fin de session : inactivité et durée absolue (B.8.3, ST-25, VM-02b)", () => {
  it("enregistre le délai d'inactivité du tenant", async () => {
    // Arrange
    const { acces, utilisateur, zone, champ, container } = await section();
    expect(champ).toHaveValue(30);
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "45");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findByRole("status")).toHaveTextContent("Fin de session enregistrée.");
    expect(acces.inactiviteMinutes).toBe(45);
    expect(await violations(container)).toEqual([]);
  });

  it("conserve la durée absolue du tenant quand seul le délai change", async () => {
    // Arrange
    const { acces, utilisateur, zone, champ, duree } = await section(accesAvecDureeAbsolue(120));
    expect(duree).toHaveValue(120);
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "45");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findByRole("status")).toBeInTheDocument();
    expect(acces.dureeAbsolueMinutes).toBe(120);
  });

  it("s'en remet à la plateforme quand la durée absolue est vidée", async () => {
    // Arrange
    const { acces, utilisateur, zone, duree } = await section(accesAvecDureeAbsolue(120));
    await utilisateur.clear(duree);

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findByRole("status")).toBeInTheDocument();
    expect(acces.dureeAbsolueMinutes).toBeNull();
  });

  it("enregistre une durée absolue plus stricte", async () => {
    // Arrange
    const { acces, utilisateur, zone, duree, container } = await section();
    expect(duree).toHaveValue(null);
    await utilisateur.type(duree, "600");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findByRole("status")).toBeInTheDocument();
    expect(acces.dureeAbsolueMinutes).toBe(600);
    expect(await violations(container)).toEqual([]);
  });

  it("explique une durée absolue hors bornes sous son champ", async () => {
    // Arrange
    const { utilisateur, zone, duree, container } = await section();
    await utilisateur.type(duree, "30");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findAllByText("Saisissez une durée absolue de session de 60 à 1440 minutes, ou laissez le champ vide"))
      .not.toHaveLength(0);
    expect(within(zone).getByLabelText(DUREE_ABSOLUE)).toHaveAttribute("aria-invalid", "true");
    expect(within(zone).getByLabelText("Délai d'inactivité (minutes)")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("explique un délai hors bornes", async () => {
    // Arrange
    const { utilisateur, zone, champ, container } = await section();
    await utilisateur.clear(champ);

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: ENREGISTRER }));

    // Assert
    expect(await within(zone).findAllByText("Saisissez un délai d'inactivité de 5 à 480 minutes")).not.toHaveLength(0);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture du délai", async () => {
    // Arrange
    const acces = new AccesMemoire();
    acces.estSessionRefusee = true;

    // Act
    rendreRoute("/administration/acces", { acces });

    // Assert
    const zone = (await screen.findByRole("heading", { name: "Fin de session" }, { timeout: 5000 })).closest("section") ?? document.body;
    expect(await within(zone).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
    expect(within(zone).queryByLabelText("Délai d'inactivité (minutes)")).not.toBeInTheDocument();
  });
});
