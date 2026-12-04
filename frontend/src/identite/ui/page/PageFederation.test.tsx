import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { FederationMemoire, JETON_EMIS } from "../../../test/FederationMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Role } from "../../domaine/modele/Acces";
import type { GroupeProvisionne } from "../../domaine/modele/Federation";

const CHEMIN = "/administration/federation";
const CUISINIER: Role = { id: "r-1", code: "cuisinier", nom: "Cuisinier", permissions: ["menu.lire"] };
const GERANT: Role = { id: "r-2", code: "gerant", nom: "Gérant", permissions: ["menu.ecrire"] };
const CUISINIERS: GroupeProvisionne = { id: "g-1", nom: "Cuisiniers", nombreMembres: 1250, roleIds: ["r-1"] };

function administrateur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "identite.administrer"];
  return configuration;
}

function federationAvecGroupes(...groupes: GroupeProvisionne[]): FederationMemoire {
  const federation = new FederationMemoire();
  federation.groupes = groupes;
  return federation;
}

function rendre(federation = new FederationMemoire(), configuration = administrateur()) {
  return { federation, ...rendreRoute(CHEMIN, { federation, configuration, acces: new AccesMemoire([CUISINIER, GERANT]) }) };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

/** Ouvre la modale du bouton nommé, une fois la page chargée. */
async function ouvrir(nom: string, federation = new FederationMemoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(federation);
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

describe("PageFederation : lecture (VF-26)", () => {
  it("montre l'état sans identite.administrer, sans aucune action d'écriture", async () => {
    // Act
    const { container } = rendre(federationAvecGroupes(CUISINIERS), new ConfigurationMemoire());

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Fédération et provisionnement" })).toBeInTheDocument();
    expect(await screen.findByText("Aucun jeton actif")).toBeInTheDocument();
    expect(screen.getByText(`${window.location.origin}/scim/v2`)).toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "Cuisiniers" })).toBeInTheDocument();
    expect(await screen.findByText("Non exigé")).toBeInTheDocument();
    expect(screen.getByText("mfa")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Émettre un jeton" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Rôles de Cuisiniers" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier la protection" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme les rôles liés d'un groupe et son nombre de membres au format local", async () => {
    // Act
    rendre(federationAvecGroupes(CUISINIERS, { id: "g-2", nom: "Stagiaires", nombreMembres: 0, roleIds: [] }));

    // Assert
    const ligne = (await screen.findByRole("cell", { name: "Cuisiniers" })).closest("tr");
    expect(ligne).not.toBeNull();
    expect(await within(ligne as HTMLElement).findByText("cuisinier — Cuisinier")).toBeInTheDocument();
    expect(within(ligne as HTMLElement).getByText(/^1\s250$/u)).toBeInTheDocument();
    expect(screen.getByText("Aucun rôle")).toBeInTheDocument();
  });

  it("pagine les groupes par dix", async () => {
    // Arrange
    const groupes = Array.from({ length: 11 }, (_, i) => ({ id: `g-${String(i)}`, nom: `Groupe ${String(i + 1).padStart(2, "0")}`,
      nombreMembres: 1, roleIds: [] }));
    const utilisateur = userEvent.setup();
    rendre(federationAvecGroupes(...groupes));
    await screen.findByRole("cell", { name: "Groupe 01" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /suivante/iu }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Groupe 11" })).toBeInTheDocument();
    expect(screen.queryByRole("cell", { name: "Groupe 01" })).not.toBeInTheDocument();
  });

  it("signale l'échec de lecture de chaque section sans proposer d'action", async () => {
    // Arrange
    const federation = new FederationMemoire();
    const refus = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    federation.lireJetonScim = refus;
    federation.listerGroupes = refus;
    federation.lireProtection = refus;

    // Act
    const { container } = rendre(federation);

    // Assert
    expect(await screen.findAllByText("Vous n'avez pas la permission pour cette action.")).toHaveLength(3);
    expect(screen.queryByRole("button", { name: "Émettre un jeton" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier la protection" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'absence de groupe provisionné", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByText("Aucun groupe provisionné pour l'instant.")).toBeInTheDocument();
  });
});

describe("PageFederation : jeton SCIM (VF-26, CA-1, ENF-08)", () => {
  it("montre le jeton une seule fois à son émission, puis seulement son état", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Émettre un jeton");
    expect(within(modale()).getByText("Le jeton ne sera montré qu'une fois : copiez-le dans l'application d'entreprise du client."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));

    // Assert
    expect(await within(modale()).findByLabelText("Jeton SCIM")).toHaveValue(JETON_EMIS);
    expect(await violations(container)).toEqual([]);
  });

  it("sélectionne le jeton entier au focus, pour le copier d'un geste", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Émettre un jeton");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));
    const champ = await within(modale()).findByLabelText<HTMLInputElement>("Jeton SCIM");

    // Act
    champ.focus();

    // Assert
    expect([champ.selectionStart, champ.selectionEnd]).toEqual([0, JETON_EMIS.length]);
  });

  it("copie le jeton dans le presse-papiers et l'annonce (CA-15)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Émettre un jeton");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Copier le jeton" }));

    // Assert
    expect(await within(modale()).findByText("Jeton copié dans le presse-papiers.")).toBeInTheDocument();
    expect(await navigator.clipboard.readText()).toBe(JETON_EMIS);
  });

  it("indique le repli sur la sélection quand le navigateur refuse la copie", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Émettre un jeton");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));
    vi.spyOn(navigator.clipboard, "writeText").mockRejectedValueOnce(new Error("refus"));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Copier le jeton" }));

    // Assert
    expect(await within(modale()).findByText("Le navigateur refuse la copie : sélectionnez le jeton et copiez-le au clavier."))
      .toBeInTheDocument();
  });

  it("ne montre plus que l'état du jeton une fois la modale fermée", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Émettre un jeton");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));
    await within(modale()).findByLabelText("Jeton SCIM");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(await screen.findByText(/^Actif, émis le/u)).toBeInTheDocument();
    expect(screen.queryByDisplayValue(JETON_EMIS)).not.toBeInTheDocument();
  });

  it("avertit qu'un renouvellement révoque le jeton actif", async () => {
    // Arrange
    const federation = new FederationMemoire();
    federation.jeton = { actif: true, emisLe: "2026-12-01T12:00:00Z" };
    const utilisateur = userEvent.setup();
    rendre(federation);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Renouveler le jeton" }));

    // Assert
    expect(within(modale()).getByText(/Le jeton actuel cessera de fonctionner à l'instant/u)).toBeInTheDocument();
  });

  it("désactive la confirmation pendant l'émission", async () => {
    // Arrange
    const federation = new FederationMemoire();
    federation.emettreJetonScim = () => new Promise(() => undefined);
    const { utilisateur } = await ouvrir("Émettre un jeton", federation);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));

    // Assert
    expect(within(modale()).getByRole("button", { name: "Émettre" })).toBeDisabled();
  });

  it("annonce l'échec de l'émission sans montrer de jeton", async () => {
    // Arrange
    const federation = new FederationMemoire();
    federation.emettreJetonScim = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    const { utilisateur, container } = await ouvrir("Émettre un jeton", federation);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Émettre" }));

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
    expect(within(modale()).queryByLabelText("Jeton SCIM")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("révoque le jeton actif après confirmation", async () => {
    // Arrange
    const federation = new FederationMemoire();
    federation.jeton = { actif: true, emisLe: "2026-12-01T12:00:00Z" };
    const { utilisateur, container } = await ouvrir("Révoquer le jeton", federation);
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Révoquer" }));

    // Assert
    expect(await screen.findByText("Aucun jeton actif")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(federation.jeton.actif).toBe(false);
  });
});

describe("PageFederation : rôles des groupes provisionnés (VF-26, CA-3, ENF-09)", () => {
  it("annonce l'échec de la lecture des rôles du tenant dans la modale, sans case à cocher", async () => {
    // Arrange
    const acces = new AccesMemoire([CUISINIER]);
    acces.listerRoles = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { federation: federationAvecGroupes(CUISINIERS), configuration: administrateur(), acces });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Rôles de Cuisiniers" }));

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
    expect(within(modale()).queryByRole("checkbox")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("remplace les rôles d'un groupe par les cases cochées", async () => {
    // Arrange
    const federation = federationAvecGroupes(CUISINIERS);
    const { utilisateur, container } = await ouvrir("Rôles de Cuisiniers", federation);
    const cuisinier = await within(modale()).findByLabelText("cuisinier — Cuisinier");
    expect(cuisinier).toBeChecked();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(cuisinier);
    await utilisateur.click(within(modale()).getByLabelText("gerant — Gérant"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les rôles" }));

    // Assert
    expect(await screen.findByText("gerant — Gérant")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(federation.groupes[0]?.roleIds).toEqual(["r-2"]);
  });

  it("dit quoi faire quand le groupe a disparu entre-temps", async () => {
    // Arrange
    const federation = federationAvecGroupes(CUISINIERS);
    const { utilisateur, container } = await ouvrir("Rôles de Cuisiniers", federation);
    await within(modale()).findByLabelText("cuisinier — Cuisinier");
    federation.groupes = [];

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les rôles" }));

    // Assert
    expect(await within(modale()).findByText("Ce groupe provisionné n'existe plus ; rechargez la liste.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });
});

describe("PageFederation : second facteur de l'administration (VF-26, CA-6, ENF-10)", () => {
  it("refuse de l'exiger depuis une session sans second facteur", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier la protection");
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale()).getByLabelText("Exiger le second facteur pour l'administration"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la protection" }));

    // Assert
    expect(await within(modale()).findByText("Ouvrez une session avec second facteur avant de l'exiger pour l'administration."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("l'exige depuis une session qui porte la preuve configurée", async () => {
    // Arrange
    const federation = new FederationMemoire();
    federation.preuvesSession = ["pwd", "c1"];
    const { utilisateur } = await ouvrir("Modifier la protection", federation);
    await utilisateur.click(within(modale()).getByLabelText("Exiger le second facteur pour l'administration"));
    const preuve = within(modale()).getByLabelText("Preuve attendue (amr ou acrs)");
    await utilisateur.clear(preuve);
    await utilisateur.type(preuve, " c1 ");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la protection" }));

    // Assert
    expect(await screen.findByText("Exigé pour l'administration")).toBeInTheDocument();
    expect(federation.protection).toEqual({ secondFacteurExige: true, preuve: "c1" });
  });

  it("signale une preuve invalide sous son champ", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier la protection");
    const preuve = within(modale()).getByLabelText("Preuve attendue (amr ou acrs)");
    await utilisateur.clear(preuve);
    await utilisateur.type(preuve, "deux mots");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la protection" }));

    // Assert
    expect(await within(modale()).findByText("Preuve invalide : 1 à 64 lettres, chiffres ou . _ : -")).toBeInTheDocument();
    expect(preuve).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });
});

describe("PageFederation : anglais (VF-26)", () => {
  it("rend l'écran en en-CA", async () => {
    // Act
    rendreRoute(CHEMIN, { federation: new FederationMemoire(), configuration: administrateur(), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Federation and provisioning" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "Issue a token" })).toBeInTheDocument();
  });
});
