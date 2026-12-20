import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PlateformeMemoire } from "../../../test/PlateformeMemoire";
import { releveDu, RelevesLicencesMemoire } from "../../../test/RelevesLicencesMemoire";
import { rendreRoute, sessionPlateforme } from "../../../test/rendu";

function memoire(statut: "ACTIF" | "SUSPENDU"): PlateformeMemoire {
  const plateforme = new PlateformeMemoire();
  plateforme.locataires = [{ id: "t-1", code: "camp", nom: "Camp Boréal", languesActives: ["fr-CA", "en-CA"],
    fuseauHoraire: "America/Toronto", administrateurInitial: "admin@exemple", statut,
    motifSuspension: statut === "SUSPENDU" ? "Fin du contrat signé" : null }];
  return plateforme;
}

describe("PageLocataire", () => {
  it("suspend un tenant actif avec un motif, puis le réactive (CA-3)", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    expect(await screen.findByText("Suspendez le tenant avant de pouvoir demander la destruction de ses données.", {}, { timeout: 5000 }))
      .toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Suspendre le tenant" }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Suspendre" }));
    expect(await screen.findByText("Indiquez un motif de 10 à 500 caractères.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(screen.getByRole("dialog")).getByLabelText("Motif"), "Contrat résilié par l'établissement");
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Suspendre" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Réactiver le tenant" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Réactiver" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Suspendre le tenant" })).toBeInTheDocument();
    expect(plateforme.locataires[0]?.statut).toBe("ACTIF");
  });

  it("refuse l'approbation par le demandeur puis atteste la destruction approuvée par une autre personne (CA-4)", async () => {
    // Arrange
    const plateforme = memoire("SUSPENDU");
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Demander la destruction" }, { timeout: 5000 }));
    const demande = screen.getByRole("dialog");
    await utilisateur.type(within(demande).getByLabelText("Motif"), "Fin du contrat signé");
    await utilisateur.type(within(demande).getByLabelText("Code du tenant (confirmation)"), "autre");
    await utilisateur.click(within(demande).getByRole("button", { name: "Demander la destruction" }));
    expect(await within(demande).findByText("Retapez exactement le code du tenant pour confirmer sa destruction.")).toBeInTheDocument();
    await utilisateur.clear(within(demande).getByLabelText("Code du tenant (confirmation)"));
    await utilisateur.type(within(demande).getByLabelText("Code du tenant (confirmation)"), "camp");
    await utilisateur.click(within(demande).getByRole("button", { name: "Demander la destruction" }));
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver la destruction" }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Détruire définitivement" }));
    expect(await screen.findByText("La destruction doit être approuvée par une autre personne que le demandeur.")).toBeInTheDocument();
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Annuler" }));
    plateforme.operateur = "operateur-b";
    await utilisateur.click(screen.getByRole("button", { name: "Approuver la destruction" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Détruire définitivement" }));

    // Assert
    expect(await screen.findByText("Destruction exécutée : 4 lignes détruites.")).toBeInTheDocument();
    expect(screen.getByRole("row", { name: "recette.recette 3" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Réactiver le tenant" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un tenant introuvable", async () => {
    // Act
    rendreRoute("/plateforme/locataires/t-inconnu", { session: sessionPlateforme(), plateforme: new PlateformeMemoire() });

    // Assert
    expect(await screen.findByText("Ce tenant est introuvable.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture de la destruction", async () => {
    // Arrange
    const plateforme = memoire("SUSPENDU");
    plateforme.estRefuse = true;

    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Destruction des données" })).toBeInTheDocument();
  });

  it("liste les modules du tenant avec leur état et le socle (MT-10 a, CA-1)", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.inactifs.set("t-1", ["menu"]);

    // Act
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Modules du tenant et leur état" }, { timeout: 5000 });
    expect(within(tableau).getByRole("row", { name: /Cycles et menus Désactivé Échanges avec les fournisseurs et la comptabilité/ })).toBeInTheDocument();
    expect(within(tableau).getByRole("row", { name: /Utilisateurs et rôles Socle, toujours actif/ })).toBeInTheDocument();
    expect(within(tableau).getByRole("row", { name: /Échanges avec les fournisseurs et la comptabilité Actif/ })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("désactive un module décoché dans la modale, sans toucher au socle (CA-2)", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les modules" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    expect(within(modale).getByRole("checkbox", { name: /Utilisateurs et rôles/ })).toBeDisabled();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Cycles et menus" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modules" }));

    // Assert
    expect(await screen.findByRole("row", { name: /Cycles et menus Désactivé/ })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(plateforme.inactifs.get("t-1")).toEqual(["menu"]);
  });

  it("explique sous la liste qu'un module encore requis ne peut pas être désactivé (CA-4)", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les modules" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("checkbox", { name: "Échanges avec les fournisseurs et la comptabilité" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les modules" }));

    // Assert
    expect(await within(modale).findByRole("group", { name: "Modules actifs" })).toHaveAccessibleDescription(
      "Un module actif a besoin d'un module que vous désactivez : désactivez-le aussi, ou gardez le module requis.");
    expect(await violations(container)).toEqual([]);
  });

  it("oublie le refus en fermant la modale", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les modules" }, { timeout: 5000 }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("checkbox", { name: "Échanges avec les fournisseurs et la comptabilité" }));
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer les modules" }));
    await screen.findAllByText(/Un module actif a besoin/);
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Annuler" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Modifier les modules" }));

    // Assert
    expect(within(screen.getByRole("dialog")).queryByText(/Un module actif a besoin/)).not.toBeInTheDocument();
  });

  it("présente décoché un module déjà désactivé", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.inactifs.set("t-1", ["menu"]);
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les modules" }, { timeout: 5000 }));

    // Assert
    expect(within(screen.getByRole("dialog")).getByRole("checkbox", { name: "Cycles et menus" })).not.toBeChecked();
    expect(within(screen.getByRole("dialog")).getByRole("checkbox", { name: "Échanges avec les fournisseurs et la comptabilité" })).toBeChecked();
  });

  it("signale un accès refusé aux modules du tenant", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.estModulesRefuses = true;

    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier les modules" })).not.toBeInTheDocument();
  });

  it("affiche l'abonnement, refuse une attribution sans offre puis attribue l'offre et ses modules (MT-10 b, CA-3, CA-5)", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.catalogueOffres = [{ id: "o-1", code: "essentielle", nom: "Essentielle", modulesInclus: ["integration"],
      modulesOptionnels: ["menu"], licencesIncluses: 2, plafondLicences: null, tarif: { abonnement: 0, licenceEnSus: 0, modules: {} } }];
    plateforme.licencesActives.set("t-1", 3);
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    expect(await screen.findByText("Aucune offre : tous les modules sont permis, sans limite de licences.", {}, { timeout: 5000 }))
      .toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Attribuer une offre" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(await within(modale).findByRole("button", { name: "Attribuer une offre" }));
    expect(await within(modale).findAllByText("Choisissez une offre.")).not.toHaveLength(0);
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Offre"), "Essentielle (essentielle)");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Attribuer une offre" }));

    // Assert
    expect(await screen.findByText("Essentielle (essentielle)")).toBeInTheDocument();
    expect(screen.getByText("Licences en sus du quota").nextElementSibling).toHaveTextContent("1");
    expect(screen.getByRole("row", { name: "Cycles et menus Désactivé Échanges avec les fournisseurs et la comptabilité" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("refuse une offre dont le plafond est déjà dépassé et oublie l'erreur à la fermeture", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.catalogueOffres = [{ id: "o-1", code: "petite", nom: "Petite", modulesInclus: [], modulesOptionnels: [], licencesIncluses: 1,
      plafondLicences: 1, tarif: { abonnement: 0, licenceEnSus: 0, modules: {} } }];
    plateforme.licencesActives.set("t-1", 3);
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });
    await utilisateur.click(await screen.findByRole("button", { name: "Attribuer une offre" }, { timeout: 5000 }));
    await utilisateur.selectOptions(await within(screen.getByRole("dialog")).findByLabelText("Offre"), "Petite (petite)");
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Attribuer une offre" }));
    expect(await screen.findByText(/plus d'utilisateurs actifs que le plafond de cette offre/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Annuler" }));

    // Assert
    await utilisateur.click(screen.getByRole("button", { name: "Attribuer une offre" }));
    expect(screen.queryByText(/plus d'utilisateurs actifs que le plafond de cette offre/)).not.toBeInTheDocument();
  });

  it("annonce un refus de lecture des offres dans la modale d'attribution", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.estOffresRefusees = true;
    const utilisateur = userEvent.setup();
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Attribuer une offre" }, { timeout: 5000 }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce un refus de lecture de l'abonnement", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.estAbonnementRefuse = true;

    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Attribuer une offre" })).not.toBeInTheDocument();
  });

  it("affiche le plafond de l'offre souscrite", async () => {
    // Arrange
    const plateforme = memoire("ACTIF");
    plateforme.catalogueOffres = [{ id: "o-1", code: "petite", nom: "Petite", modulesInclus: [], modulesOptionnels: [], licencesIncluses: 1,
      plafondLicences: 4, tarif: { abonnement: 0, licenceEnSus: 0, modules: {} } }];
    plateforme.abonnements.set("t-1", "o-1");

    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    expect((await screen.findByText("Plafond de licences", {}, { timeout: 5000 })).nextElementSibling).toHaveTextContent("4");
  });

  it("montre les relevés des licences du tenant, sans action d'écriture (VF-32, CA-9)", async () => {
    // Arrange
    const plateforme = memoire("SUSPENDU");
    const releves = new RelevesLicencesMemoire();
    releves.historique = [releveDu("2026-03-01", 12), releveDu("2026-03-02", 14)];
    plateforme.relevesParTenant.set("t-1", releves);

    // Act
    const { container } = rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Relevés quotidiens des licences, du plus récent au plus ancien" }, { timeout: 5000 });
    expect(within(tableau).getAllByRole("rowheader").map((jour) => jour.textContent)).toEqual(["2 mars 2026", "1 mars 2026"]);
    expect(within(tableau).getAllByRole("cell")[0]).toHaveTextContent("14");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un tenant sans relevé dans la console", async () => {
    // Act
    rendreRoute("/plateforme/locataires/t-1", { session: sessionPlateforme(), plateforme: memoire("ACTIF") });

    // Assert
    expect(await screen.findByText("Aucun relevé pour cette période.", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});
