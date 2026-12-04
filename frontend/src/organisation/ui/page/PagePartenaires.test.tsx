import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Installation } from "../../domaine/modele/Installation";
import type { Partenaire } from "../../domaine/modele/Partenaire";
import { violations } from "../../../test/accessibilite";
import { OrganisationMemoire } from "../../../test/OrganisationMemoire";
import { PartenaireMemoire } from "../../../test/PartenaireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/partenaires";
const CAMP: Installation = { id: "i-camp", code: "CAMP-LAC", nom: "Camp du lac", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: null, regionId: null, fuseau: "America/Toronto", capacite: null, version: 0 };
const FERME: Installation = { ...CAMP, id: "i-ferme", code: "CAF-SUD", nom: "Cafétéria Sud", activeAu: "2025-01-01", estActive: false };
const CUISINE: Partenaire = { id: "p-cuisine", code: "CUISINE-LAC", nom: "Cuisine du lac", nature: "PRESTATAIRE", numeroExterne: null };
const DENREES: Partenaire = { id: "p-denrees", code: "DENREES", nom: "Denrées du nord", nature: "FOURNISSEUR", numeroExterne: "F-0042" };

type Utilisateur = ReturnType<typeof userEvent.setup>;

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function rendre(partenaires: PartenaireMemoire = new PartenaireMemoire([CUISINE, DENREES])) {
  return rendreRoute(CHEMIN, { partenaires, organisation: new OrganisationMemoire([CAMP, FERME]) });
}

async function affecter(utilisateur: Utilisateur, debut: string, fin = ""): Promise<void> {
  await utilisateur.click(screen.getByRole("button", { name: "Affecter à un site" }));
  const site = within(modale()).getByLabelText("Site");
  await within(site).findByRole("option", { name: "CAMP-LAC — Camp du lac" });
  await utilisateur.selectOptions(site, "CAMP-LAC — Camp du lac");
  await utilisateur.type(within(modale()).getByLabelText("Premier jour"), debut);
  if (fin !== "") await utilisateur.type(within(modale()).getByLabelText("Fin (facultatif, exclue)"), fin);
  await utilisateur.click(within(modale()).getByRole("button", { name: "Affecter au site" }));
}

async function ouvrirAffectations(utilisateur: Utilisateur): Promise<void> {
  await utilisateur.click(await screen.findByRole("button", { name: "Affectations de CUISINE-LAC" }));
}

describe("PagePartenaires", () => {
  it("liste les prestataires, puis les fournisseurs avec leur numéro externe", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    expect(await screen.findByRole("cell", { name: "CUISINE-LAC — Cuisine du lac" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Fournisseurs (1)" }));

    // Assert
    expect(screen.getByRole("button", { name: "Fournisseurs (1)" })).toHaveAttribute("aria-pressed", "true");
    const [, ligne] = within(screen.getByRole("table")).getAllByRole("row");
    expect(ligne).toHaveTextContent("DENREES — Denrées du nordNuméro externe : F-0042FournisseurNe dessert pas de site");
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucun prestataire n'est inscrit", async () => {
    // Act
    rendre(new PartenaireMemoire([]));

    // Assert
    expect(await screen.findByText("Aucun prestataire n'est inscrit.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { partenaires: new PartenaireMemoire([], { panne: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("inscrit un fournisseur, de la nature de la liste affichée, au code normalisé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(new PartenaireMemoire([]));
    await utilisateur.click(await screen.findByRole("button", { name: "Fournisseurs (0)" }));
    await utilisateur.click(screen.getByRole("button", { name: "Nouvelle organisation" }));
    expect(within(modale()).getByLabelText("Nature")).toHaveValue("FOURNISSEUR");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "denrees");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Denrées du nord");
    await utilisateur.type(within(modale()).getByLabelText("Numéro externe (facultatif)"), "F-0042");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Inscrire l'organisation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: /DENREES — Denrées du nord/ })).toHaveTextContent("Numéro externe : F-0042");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous chaque champ ce qu'il faut corriger, et refuse un code déjà utilisé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Nouvelle organisation" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Inscrire l'organisation" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(within(modale()).getByLabelText("Nom")).toHaveAccessibleDescription("Saisissez un nom de 2 à 150 caractères.");
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Code"), "CUISINE-LAC");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Autre cuisine");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Inscrire l'organisation" }));
    expect(await within(modale()).findByText(/Ce code d'organisation partenaire est déjà utilisé/)).toBeInTheDocument();
  });

  it("affecte le prestataire à un site actif, puis termine l'affectation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await ouvrirAffectations(utilisateur);
    expect(await screen.findByText("Ce prestataire n'est affecté à aucun site.")).toBeInTheDocument();
    await affecter(utilisateur, "2030-01-01");
    const terminer = await screen.findByRole("button", { name: "Terminer l'affectation à CAMP-LAC — Camp du lac du 2030-01-01" });
    expect(screen.getByRole("region", { name: "Affectations de Cuisine du lac" })).toHaveTextContent("Sans fin prévue");
    await utilisateur.click(terminer);
    await utilisateur.type(within(modale()).getByLabelText("Date de fin"), "2030-03-01");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Terminer l'affectation" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "2030-03-01" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Terminer l'affectation à/ })).not.toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Affectations de Cuisine du lac" })).toHaveFocus();
  });

  it("ne propose que les sites actifs et refuse une affectation qui en chevauche une autre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await ouvrirAffectations(utilisateur);
    await affecter(utilisateur, "2030-01-01");
    await screen.findByRole("cell", { name: "2030-01-01" });

    // Act
    await affecter(utilisateur, "2030-06-01", "2030-09-01");

    // Assert
    expect(await within(modale()).findByRole("alert"))
      .toHaveTextContent("Ce prestataire est déjà affecté à ce site pendant cette période. Choisissez une autre période.");
    expect(within(within(modale()).getByLabelText("Site")).queryByRole("option", { name: "CAF-SUD — Cafétéria Sud" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("explique une affectation qui dépasse la fermeture prévue du site (VF-01d)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const partenaires = new PartenaireMemoire([CUISINE, DENREES]);
    partenaires.affecter = () => Promise.reject(new ErreurApi(422, "organisation.affectation.apres-fermeture"));
    const { container } = rendre(partenaires);
    await ouvrirAffectations(utilisateur);

    // Act
    await affecter(utilisateur, "2030-01-01");

    // Assert
    expect(await within(modale()).findByRole("alert"))
      .toHaveTextContent("Ce site ferme avant la fin de cette affectation. Fixez une fin au plus tard le jour de sa fermeture.");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse une fin sans date, en nommant le champ", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre();
    await ouvrirAffectations(utilisateur);
    await affecter(utilisateur, "2030-01-01");
    await utilisateur.click(await screen.findByRole("button", { name: /Terminer l'affectation à/ }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Terminer l'affectation" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(within(modale()).getByLabelText("Date de fin")).toHaveAccessibleDescription("Indiquez la date de fin de l'affectation.");
    expect(await violations(container)).toEqual([]);
  });

  it("présente terminée une affectation passée, sans action", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await ouvrirAffectations(utilisateur);

    // Act
    await affecter(utilisateur, "2020-01-01", "2021-01-01");

    // Assert
    const [, ligne] = within(await screen.findByRole("region", { name: "Affectations de Cuisine du lac" })).getAllByRole("row");
    expect(ligne).toHaveTextContent("CAMP-LAC — Camp du lac2020-01-012021-01-01Terminée");
    expect(screen.queryByRole("button", { name: /Terminer l'affectation à/ })).not.toBeInTheDocument();
  });

  it("présente à venir une affectation qui n'a pas commencé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await ouvrirAffectations(utilisateur);

    // Act
    await affecter(utilisateur, "2030-01-01");

    // Assert
    expect(await screen.findByRole("cell", { name: "À venir" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Terminer l'affectation à CAMP-LAC — Camp du lac du 2030-01-01" })).toBeInTheDocument();
  });

  it("signale un site qu'il ne peut plus lire, sans proposer de site à l'affectation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const affectation = { id: "a", partenaire: CUISINE.id, installationId: "i-autre", debut: "2026-01-01", fin: null, etat: "EN_COURS" as const,
      estOuverte: true };
    rendreRoute(CHEMIN, { partenaires: new PartenaireMemoire([CUISINE], { affectations: [affectation] }),
      organisation: new OrganisationMemoire([], { panne: new ErreurApi(403, "commun.securite.acces-refuse") }) });
    await ouvrirAffectations(utilisateur);
    expect(await screen.findByRole("cell", { name: "Site introuvable" })).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Affecter à un site" }));

    // Assert
    expect(within(within(modale()).getByLabelText("Site")).getAllByRole("option")).toHaveLength(1);
  });

  it("annonce l'échec de lecture des affectations", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { partenaires: new PartenaireMemoire([CUISINE], { panneAffectations: new ErreurApi(403, "commun.securite.acces-refuse") }) });

    // Act
    await ouvrirAffectations(utilisateur);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("nomme le champ manquant de l'affectation et de sa fin", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await ouvrirAffectations(utilisateur);
    await utilisateur.click(screen.getByRole("button", { name: "Affecter à un site" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Affecter au site" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez le site desservi.")).toBeInTheDocument();
  });
});
