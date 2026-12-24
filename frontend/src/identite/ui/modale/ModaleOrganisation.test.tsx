import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { PeriodeRattachement } from "../../domaine/modele/Acces";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { rendreRoute } from "../../../test/rendu";

const JEANNE = { id: "u-1", sujet: "jtremblay", nomAffiche: "Jeanne Tremblay", estActif: true };
const BOREALE = { id: "p-1", code: "BOREALE", nom: "Cuisine boréale", nature: "PRESTATAIRE" };
const DENREES = { id: "p-2", code: "DENREES", nom: "Denrées du nord", nature: "FOURNISSEUR" };
const AUJOURDHUI = "2026-12-23";
const DONNEUR_DEPUIS_JANVIER: PeriodeRattachement = { cible: { nature: "DONNEUR_ORDRE" }, debut: "2026-01-05", fin: null };

function memoire(...periodes: PeriodeRattachement[]): AccesMemoire {
  const acces = new AccesMemoire([], [JEANNE]);
  acces.organisations = [BOREALE, DENREES];
  acces.aujourdhui = AUJOURDHUI;
  if (periodes.length > 0) acces.appartenances.set(JEANNE.id, periodes);
  return acces;
}

async function ouvrir(acces: AccesMemoire) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/administration/acces", { acces });
  await utilisateur.click(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" }, { timeout: 5000 }));
  return { utilisateur, ...rendu, modale: screen.getByRole("dialog") };
}

describe("Rattachement d'un utilisateur (VF-01c, VF-85, ADR 0201)", () => {
  it("dit qu'un utilisateur sans rattachement n'a aucun accès et exige un choix explicite", async () => {
    // Arrange
    const acces = memoire();
    const { utilisateur, modale, container } = await ouvrir(acces);
    expect(await within(modale).findByText("Aucun rattachement en vigueur : cet utilisateur n'a aucun accès.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Rattachement")).toHaveValue("");
    expect(within(modale).queryByRole("button", { name: "Mettre fin au rattachement" })).not.toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le rattachement" }));

    // Assert
    expect(await within(modale).findByText("Choisissez le donneur d'ordre ou une organisation partenaire.")).toBeInTheDocument();
    expect(acces.appartenances.has(JEANNE.id)).toBe(false);
    expect(await violations(container)).toEqual([]);
  });

  it("rattache explicitement au donneur d'ordre à compter d'aujourd'hui", async () => {
    // Arrange
    const acces = memoire();
    const { utilisateur, modale } = await ouvrir(acces);
    await utilisateur.selectOptions(await within(modale).findByLabelText("Rattachement"), "le donneur d'ordre");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le rattachement" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(acces.appartenances.get(JEANNE.id)).toEqual([{ cible: { nature: "DONNEUR_ORDRE" }, debut: AUJOURDHUI, fin: null }]);
  });

  it("rattache au prestataire choisi un utilisateur du donneur d'ordre en terminant sa période aujourd'hui", async () => {
    // Arrange
    const acces = memoire(DONNEUR_DEPUIS_JANVIER);
    const { utilisateur, modale, container } = await ouvrir(acces);
    expect(await within(modale).findByText("Rattachement en vigueur : le donneur d'ordre, depuis le 5 janvier 2026")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Rattachement")).toHaveValue("donneur-ordre");
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Rattachement"), "BOREALE — Cuisine boréale (prestataire)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le rattachement" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" })).toBeInTheDocument();
    expect(acces.appartenances.get(JEANNE.id)).toEqual([
      { cible: { nature: "ORGANISATION_PARTENAIRE", partenaireId: BOREALE.id }, debut: AUJOURDHUI, fin: null },
      { ...DONNEUR_DEPUIS_JANVIER, fin: AUJOURDHUI }]);
  });

  it("liste l'historique daté, la période la plus récente d'abord", async () => {
    // Act
    const { modale, container } = await ouvrir(memoire(
      { cible: { nature: "ORGANISATION_PARTENAIRE", partenaireId: DENREES.id }, debut: "2026-06-01", fin: null },
      { ...DONNEUR_DEPUIS_JANVIER, fin: "2026-06-01" }));

    // Assert
    const historique = await within(modale).findByRole("region", { name: "Historique des rattachements" });
    expect(within(historique).getAllByRole("listitem").map((element) => element.textContent)).toEqual([
      "DENREES — Denrées du nord (fournisseur) : depuis le 1 juin 2026",
      "le donneur d'ordre : du 5 janvier 2026 au 1 juin 2026 (exclu)"]);
    expect(within(modale).getByLabelText("Rattachement")).toHaveValue(DENREES.id);
    expect(await violations(container)).toEqual([]);
  });

  it("met fin au rattachement : l'utilisateur n'a plus aucun accès", async () => {
    // Arrange
    const acces = memoire(DONNEUR_DEPUIS_JANVIER);
    const { utilisateur, modale } = await ouvrir(acces);

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Mettre fin au rattachement" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Organisation de Jeanne Tremblay" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(acces.appartenances.get(JEANNE.id)).toEqual([{ ...DONNEUR_DEPUIS_JANVIER, fin: AUJOURDHUI }]);
  });

  it("annonce l'échec de la fin du rattachement", async () => {
    // Arrange
    const acces = memoire(DONNEUR_DEPUIS_JANVIER);
    acces.retirerOrganisation = () => Promise.reject(new ErreurApi(409, "identite.appartenance.modifiee"));
    const { utilisateur, modale } = await ouvrir(acces);

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Mettre fin au rattachement" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
  });

  it("signale une organisation rattachée qui n'existe plus", async () => {
    // Act
    const { modale } = await ouvrir(memoire({ cible: { nature: "ORGANISATION_PARTENAIRE", partenaireId: "p-disparue" }, debut: "2026-01-05",
      fin: null }));

    // Assert
    expect(await within(modale).findByText("Rattachement en vigueur : une organisation partenaire qui n'existe plus, depuis le 5 janvier 2026"))
      .toBeInTheDocument();
  });

  it("explique le refus d'une organisation devenue introuvable", async () => {
    // Arrange
    const acces = memoire();
    const { utilisateur, modale, container } = await ouvrir(acces);
    await utilisateur.selectOptions(await within(modale).findByLabelText("Rattachement"), "BOREALE — Cuisine boréale (prestataire)");
    acces.organisations = [];

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer le rattachement" }));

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
    expect(within(modale).queryByRole("button", { name: "Enregistrer le rattachement" })).not.toBeInTheDocument();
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
