import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { rendreRoute } from "../../../test/rendu";

const JEANNE = { id: "u-1", sujet: "jtremblay", nomAffiche: "Jeanne Tremblay", estActif: true };

async function ouvrir(acces: AccesMemoire) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/administration/acces", { acces });
  await utilisateur.click(await screen.findByRole("button", { name: "Identités de Jeanne Tremblay" }, { timeout: 5000 }));
  return { utilisateur, ...rendu, modale: screen.getByRole("dialog") };
}

describe("Identités de connexion d'un compte (MT-12 a, CA-8)", () => {
  it("rattache puis détache une identité", async () => {
    // Arrange
    const acces = new AccesMemoire([], [JEANNE]);
    const { utilisateur, modale, container } = await ouvrir(acces);
    expect(await within(modale).findByText("Aucune identité rattachée : cette personne ne peut pas encore se connecter.")).toBeInTheDocument();
    await utilisateur.type(within(modale).getByLabelText("Identifiant externe"), "oid-jeanne");
    await utilisateur.click(within(modale).getByRole("button", { name: "Rattacher l'identité" }));
    const detacher = await within(modale).findByRole("button", { name: "Détacher oid-jeanne" });
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(detacher);

    // Assert
    expect(await within(modale).findByText("Aucune identité rattachée : cette personne ne peut pas encore se connecter.")).toBeInTheDocument();
    expect(acces.identites.get("u-1")).toEqual([]);
  });

  it("explique un identifiant invalide", async () => {
    // Arrange
    const { utilisateur, modale, container } = await ouvrir(new AccesMemoire([], [JEANNE]));
    await utilisateur.type(within(modale).getByLabelText("Identifiant externe"), "deux mots");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Rattacher l'identité" }));

    // Assert
    expect(await within(modale).findByText("Saisissez l'identifiant externe de la personne, sans espace")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre une seule fois le code d'invitation émis", async () => {
    // Arrange
    const acces = new AccesMemoire([], [JEANNE]);
    const { utilisateur, modale } = await ouvrir(acces);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Émettre une invitation" }));

    // Assert
    expect(await within(modale).findByRole("status")).toHaveTextContent("Code à transmettre : code-1");
    expect(acces.invitations).toBe(1);
  });

  it("annonce les refus de lecture et d'invitation", async () => {
    // Arrange
    const acces = new AccesMemoire([], [JEANNE]);
    acces.estIdentitesRefusees = true;
    const { utilisateur, modale, container } = await ouvrir(acces);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Émettre une invitation" }));

    // Assert
    expect(await within(modale).findAllByText("Vous n'avez pas la permission pour cette action.")).toHaveLength(2);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce le refus d'un détachement", async () => {
    // Arrange
    const acces = new AccesMemoire([], [JEANNE]);
    acces.identites.set("u-1", [{ id: "x-1", emetteur: "https://idp.exemple.ca/a", sujetExterne: "oid-jeanne" }]);
    const { utilisateur, modale } = await ouvrir(acces);
    const detacher = await within(modale).findByRole("button", { name: "Détacher oid-jeanne" });
    acces.estIdentitesRefusees = true;

    // Act
    await utilisateur.click(detacher);

    // Assert
    expect(await within(modale).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });
});
