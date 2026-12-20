import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import { REFERENCES_TRAITEUR, TraiteurMemoire, type DonneesTraiteur } from "../../../test/TraiteurMemoire";

const CHEMIN = "/resident/traiteur/nouvelle";

function rendre(donnees: DonneesTraiteur = {}) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "traiteur.demander"];
  const traiteur = new TraiteurMemoire(donnees);
  return { ...rendreRoute(CHEMIN, { traiteur, configuration }), traiteur };
}

describe("PageNouvelleDemande", () => {
  it("présente une colonne de champs libellés, le délai minimal en aide et seuls les types en vigueur ; conforme", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const formulaire = await screen.findByRole("form", { name: "Nouvelle demande" });
    expect(screen.getByRole("heading", { level: 1, name: "Nouvelle demande" })).toBeInTheDocument();
    const types = within(formulaire).getByLabelText("Type de service (obligatoire)");
    expect(within(types).getAllByRole("option").map((option) => option.textContent)).toEqual(["Choisir…", "Pause-café", "BBQ"]);
    expect(within(formulaire).getByLabelText("Date (obligatoire)")).toHaveAccessibleDescription("Au moins 72 h à l'avance.");
    expect(within(formulaire).getByLabelText("Restrictions alimentaires")).toHaveAccessibleDescription(/ne nommez personne/);
    expect(within(formulaire).getByLabelText("Site (obligatoire)")).toHaveValue("s-lac");
    expect(screen.getByRole("link", { name: "Annuler" })).toHaveAttribute("href", "/resident/traiteur");
    expect(within(formulaire).queryByRole("group", { name: "Avis par courriel (facultatif)" })).toBeNull();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme chaque champ refusé sans rien envoyer ; conforme avec les erreurs affichées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre();
    const formulaire = await screen.findByRole("form", { name: "Nouvelle demande" });

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Envoyer la demande" }));

    // Assert
    expect(await within(formulaire).findByText("Choisissez un type de service offert.")).toBeInTheDocument();
    expect(within(formulaire).getByText("Indiquez la date du service.")).toBeInTheDocument();
    expect(within(formulaire).getByText("Indiquez un nombre de personnes de 1 à 500.")).toBeInTheDocument();
    expect(within(formulaire).getByLabelText("Lieu (obligatoire)")).toHaveAttribute("aria-invalid", "true");
    expect(traiteur.depots).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("offre l'avis par courriel lorsque l'organisation l'active et envoie l'adresse consentie ; conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, traiteur } = rendre({ mesDemandes: [], references: { ...REFERENCES_TRAITEUR, avisCourrielResident: true } });
    const formulaire = await screen.findByRole("form", { name: "Nouvelle demande" });
    const groupe = within(formulaire).getByRole("group", { name: "Avis par courriel (facultatif)" });
    const courriel = within(groupe).getByLabelText("Courriel pour être avisé");
    expect(courriel).toHaveAttribute("type", "email");
    expect(courriel).toHaveAccessibleDescription(/qu'un lien vers « Mes demandes »/);
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(formulaire).getByLabelText("Type de service (obligatoire)"), "t-pause");
    await utilisateur.type(within(formulaire).getByLabelText("Date (obligatoire)"), "2026-12-20");
    await utilisateur.type(within(formulaire).getByLabelText("Heure (obligatoire)"), "10:00");
    await utilisateur.type(within(formulaire).getByLabelText("Nombre de personnes (obligatoire)"), "18");
    await utilisateur.type(within(formulaire).getByLabelText("Lieu (obligatoire)"), "Salle B");
    await utilisateur.type(courriel, "alex@exemple.test");
    await utilisateur.click(within(groupe).getByRole("checkbox", { name: "J'accepte de recevoir ces avis à cette adresse" }));

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Envoyer la demande" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Mes demandes" })).toBeInTheDocument();
    expect(traiteur.depots[0]).toMatchObject({ courrielAvis: "alex@exemple.test", consentementAvis: true });
  });

  it("dit que le délai minimal n'est pas respecté", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ pannes: { depot: new ErreurApi(400, "commun.validation.invalide", [{ champ: "date", code: "traiteur.demande.delai-insuffisant" }]) } });
    const formulaire = await screen.findByRole("form", { name: "Nouvelle demande" });

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Envoyer la demande" }));

    // Assert
    expect(await within(formulaire).findByText("La demande doit être faite plus tôt : respectez le délai minimal indiqué."))
      .toBeInTheDocument();
  });

  it("fait choisir le site lorsqu'il y en a plusieurs", async () => {
    // Act
    rendre({ references: { ...REFERENCES_TRAITEUR, sites: [...REFERENCES_TRAITEUR.sites, { id: "s-nord", nom: "Camp Nord" }] } });

    // Assert
    expect(await screen.findByLabelText("Site (obligatoire)")).toHaveValue("");
  });

  it("explique qu'aucun type de service n'est offert", async () => {
    // Act
    rendre({ references: { ...REFERENCES_TRAITEUR, typesTraiteur: REFERENCES_TRAITEUR.typesTraiteur.filter((type) => !type.estEnVigueur) } });

    // Assert
    expect(await screen.findByText(/Aucun type de service de traiteur n'est offert/)).toBeInTheDocument();
    expect(screen.queryByRole("form")).toBeNull();
  });

  it("explique qu'aucun site n'est ouvert aux demandes", async () => {
    // Act
    rendre({ references: { ...REFERENCES_TRAITEUR, sites: [] } });

    // Assert
    expect(await screen.findByText("Aucun site n'est ouvert à vos demandes pour l'instant.")).toBeInTheDocument();
  });

  it("signale une panne des références", async () => {
    // Act
    rendre({ pannes: { references: new ErreurApi(500, "commun.erreur-interne") } });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
  });
});
