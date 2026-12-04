import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { rendreRoute } from "../../../test/rendu";

const JEANNE = { id: "u-1", sujet: "jtremblay", nomAffiche: "Jeanne Tremblay", estActif: true };
const BOREALE = { id: "p-1", code: "BOREALE", nom: "Cuisine boréale", nature: "PRESTATAIRE" };
const DENREES = { id: "p-2", code: "DENREES", nom: "Denrées du nord", nature: "FOURNISSEUR" };

function memoire(appartenance?: string): AccesMemoire {
  const acces = new AccesMemoire([], [JEANNE]);
  acces.organisations = [BOREALE, DENREES];
  if (appartenance !== undefined) acces.appartenances.set(JEANNE.id, appartenance);
  return acces;
}

async function ouvrir(acces: AccesMemoire) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/administration/acces", { acces });
  await utilisateur.click(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" }, { timeout: 5000 }));
  return { utilisateur, ...rendu, modale: screen.getByRole("dialog") };
}

describe("Organisation d'un utilisateur (VF-01c, CA-1 et CA-7)", () => {
  it("rattache au prestataire choisi un utilisateur du donneur d'ordre", async () => {
    // Arrange
    const acces = memoire();
    const { utilisateur, modale, container } = await ouvrir(acces);
    expect(await within(modale).findByText("Organisation actuelle : le donneur d'ordre (aucune organisation partenaire)"))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Organisation"), "BOREALE — Cuisine boréale (prestataire)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'organisation" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(acces.appartenances.get(JEANNE.id)).toBe(BOREALE.id);
  });

  it("montre l'organisation actuelle et rend l'utilisateur au donneur d'ordre", async () => {
    // Arrange
    const acces = memoire(DENREES.id);
    const { utilisateur, modale } = await ouvrir(acces);
    expect(await within(modale).findByText("Organisation actuelle : DENREES — Denrées du nord (fournisseur)")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Organisation")).toHaveValue(DENREES.id);
    await utilisateur.selectOptions(within(modale).getByLabelText("Organisation"), "le donneur d'ordre (aucune organisation partenaire)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'organisation" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" })).toBeInTheDocument();
    expect(acces.appartenances.has(JEANNE.id)).toBe(false);
  });

  it("signale une organisation rattachée qui n'existe plus", async () => {
    // Act
    const { modale } = await ouvrir(memoire("p-disparue"));

    // Assert
    expect(await within(modale).findByText("Organisation actuelle : une organisation partenaire qui n'existe plus")).toBeInTheDocument();
  });

  it("explique le refus d'une organisation devenue introuvable", async () => {
    // Arrange
    const acces = memoire();
    const { utilisateur, modale, container } = await ouvrir(acces);
    await utilisateur.selectOptions(await within(modale).findByLabelText("Organisation"), "BOREALE — Cuisine boréale (prestataire)");
    acces.organisations = [];

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'organisation" }));

    // Assert
    expect(await within(modale).findByText("Cette organisation partenaire est introuvable. Choisissez-en une de la liste."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const acces = memoire();
    acces.estOrganisationRefusee = true;

    // Act
    const { modale } = await ouvrir(acces);

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
    expect(within(modale).queryByRole("button", { name: "Enregistrer l'organisation" })).not.toBeInTheDocument();
  });

  it("annonce un refus de lecture des organisations", async () => {
    // Arrange
    const acces = memoire();
    acces.listerOrganisations = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));

    // Act
    const { modale } = await ouvrir(acces);

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
  });
});
