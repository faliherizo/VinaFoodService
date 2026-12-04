import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { violations } from "../../../test/accessibilite";
import { AnnuaireMemoire, PARAMETRES_VIDES } from "../../../test/AnnuaireMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Role } from "../../domaine/modele/Acces";

const CHEMIN = "/administration/annuaire";
const PHARMACIEN: Role = { id: "r-1", code: "pharmacien", nom: "Pharmacien", permissions: ["patient.lire"] };
const GROUPE = "CN=Pharmaciens,OU=Groupes,DC=exemple,DC=test";

function administrateur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "identite.administrer"];
  return configuration;
}

function rendre(annuaire = new AnnuaireMemoire(), configuration = administrateur()) {
  return { annuaire, ...rendreRoute(CHEMIN, { annuaire, configuration, acces: new AccesMemoire([PHARMACIEN]) }) };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

/** Ouvre la modale du bouton nommé, une fois la page chargée. */
async function ouvrir(nom: string, annuaire = new AnnuaireMemoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(annuaire);
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

describe("PageAnnuaire : paramètres de l'annuaire (VM-06, CA-3, CA-13)", () => {
  it("montre les paramètres en lecture seule sans identite.administrer, secret jamais affiché", async () => {
    // Act
    const { container } = rendre(new AnnuaireMemoire(), new ConfigurationMemoire());

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Annuaire et second facteur" })).toBeInTheDocument();
    expect(await screen.findByText("Non configuré : fourni par l'exploitation au coffre")).toBeInTheDocument();
    expect(screen.getAllByText("Non renseigné")).toHaveLength(5);
    expect(screen.getByText("Inactif")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier les paramètres de l'annuaire" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter une correspondance" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter une plage" })).not.toBeInTheDocument();
    expect(await screen.findByText("Aucune plage déclarée : le second facteur est exigé partout.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse une adresse ldap:// sous son champ, puis enregistre une adresse ldaps:// sur la version lue", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    const { utilisateur, container } = await ouvrir("Modifier les paramètres de l'annuaire", annuaire);
    const url = within(modale()).getByLabelText("Adresse de l'annuaire");
    expect(url).toHaveAccessibleDescription("ldaps:// seulement, par exemple ldaps://ad.etablissement.local:636");
    expect(within(modale()).queryByLabelText(/secret/iu)).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(url, "ldap://ad.exemple.test");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByText("Seule une adresse ldaps:// est acceptée : ldap:// et StartTLS sont refusés.")).toBeInTheDocument();
    expect(url).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(url);
    await utilisateur.type(url, "ldaps://ad.exemple.test");
    await utilisateur.click(within(modale()).getByLabelText("Annuaire actif : la connexion par le compte de l'établissement est proposée"));
    await utilisateur.type(within(modale()).getByLabelText("Certificat de l'autorité de certification (PEM)"), "-----BEGIN CERTIFICATE-----");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await screen.findByText("ldaps://ad.exemple.test")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByText("Actif")).toBeInTheDocument();
    expect(screen.getByText("Fourni")).toBeInTheDocument();
    expect(annuaire.parametres).toMatchObject({ estActif: true, url: "ldaps://ad.exemple.test", certificatAutorite: "-----BEGIN CERTIFICATE-----", version: 1 });
  });

  it("dit sous chaque champ une adresse mal formée et un certificat qui n'est pas en PEM, liés et signalés", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier les paramètres de l'annuaire");
    const [url, certificat] = [within(modale()).getByLabelText("Adresse de l'annuaire"),
      within(modale()).getByLabelText("Certificat de l'autorité de certification (PEM)")];
    await utilisateur.type(url, "ad.exemple.test");
    await utilisateur.type(certificat, "pas un certificat");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByText(/Collez un ou plusieurs certificats d'autorité X.509/u)).toBeInTheDocument();
    expect(certificat).toHaveAttribute("aria-invalid", "true");
    expect(certificat).toHaveAccessibleDescription(/BEGIN CERTIFICATE.*X\.509/u);
    expect(url).toHaveAccessibleDescription(/ldaps:\/\/hôte ou ldaps:\/\/hôte:port/u);
    expect(await violations(container)).toEqual([]);
  });

  it("nomme l'auteur d'une modification concurrente, recharge la version courante puis enregistre (ADR 0040)", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.parametres = { ...PARAMETRES_VIDES, url: "ldaps://ad.exemple.test", secretServiceConfigure: true };
    annuaire.auteurConcurrent = "Dre Alice Tremblay";
    const { utilisateur, container } = await ouvrir("Modifier les paramètres de l'annuaire", annuaire);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    expect(await within(modale()).findByText(/Dre Alice Tremblay a enregistré une autre version/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));
    expect(await within(modale()).findByText(/Version courante rechargée/u)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await screen.findByText("Configuré (déposé au coffre par l'exploitation)")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(annuaire.parametres.version).toBe(2);
  });

  it("annonce une lecture refusée des paramètres", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.lireParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));

    // Act
    rendre(annuaire);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce un rechargement refusé", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.auteurConcurrent = "Dre Alice Tremblay";
    const { utilisateur } = await ouvrir("Modifier les paramètres de l'annuaire", annuaire);
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));
    await within(modale()).findByText(/Dre Alice Tremblay/u);
    annuaire.lireParametres = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Une erreur inattendue s'est produite. Réessayez plus tard.")).toBeInTheDocument();
  });

  it("annonce une version requise (428) par l'alerte commune", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.definirParametres = () => Promise.reject(new ErreurApi(428, "commun.conflit.version-requise", []));
    const { utilisateur } = await ouvrir("Modifier les paramètres de l'annuaire", annuaire);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("La version lue est inconnue.");
  });
});

describe("PageAnnuaire : groupes de l'annuaire → rôles (VM-06, CA-5)", () => {
  it("ajoute une correspondance, nommée par le rôle, après un DN refusé sous son champ", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Ajouter une correspondance");
    expect(await within(modale()).findByRole("option", { name: "pharmacien — Pharmacien" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Groupe (DN)"), "Pharmaciens");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Rôle"), "r-1");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));
    expect(await within(modale()).findByText(/Saisissez un nom distinctif valide/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale()).getByLabelText("Groupe (DN)"));
    await utilisateur.type(within(modale()).getByLabelText("Groupe (DN)"), GROUPE);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    const ligne = (await screen.findByRole("cell", { name: GROUPE })).closest("tr") ?? document.body;
    expect(within(ligne).getByRole("cell", { name: "pharmacien — Pharmacien" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce des rôles illisibles et ne propose alors aucun rôle", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const acces = new AccesMemoire([PHARMACIEN]);
    acces.listerRoles = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    rendreRoute(CHEMIN, { annuaire: new AnnuaireMemoire(), configuration: administrateur(), acces });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une correspondance" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
    expect(within(within(modale()).getByLabelText("Rôle")).getAllByRole("option").map((option) => option.textContent))
      .toEqual(["Choisir un rôle"]);
  });

  it("refuse une correspondance déjà déclarée (409)", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.correspondances = [{ id: "g-1", groupe: GROUPE, roleId: "r-1" }];
    const { utilisateur } = await ouvrir("Ajouter une correspondance", annuaire);
    await utilisateur.type(within(modale()).getByLabelText("Groupe (DN)"), GROUPE);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Rôle"), "r-1");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce groupe correspond déjà à ce rôle.");
  });

  it("retire une correspondance après confirmation, et nomme un rôle inconnu par son identifiant", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.correspondances = [{ id: "g-1", groupe: GROUPE, roleId: "r-disparu" }];
    const { utilisateur, container } = await ouvrir(`Retirer la correspondance ${GROUPE}`, annuaire);
    expect(screen.getByRole("cell", { name: "r-disparu" })).toBeInTheDocument();
    expect(within(modale()).getByText(/perdront le rôle correspondant à leur prochaine connexion/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la correspondance" }));

    // Assert
    expect(await screen.findByText("Aucune correspondance : aucune personne de l'annuaire ne peut se connecter.")).toBeInTheDocument();
    expect(annuaire.correspondances).toEqual([]);
  });

  it("annonce dans la modale une correspondance déjà retirée par une autre personne (404)", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.correspondances = [{ id: "g-1", groupe: GROUPE, roleId: "r-1" }];
    const { utilisateur } = await ouvrir(`Retirer la correspondance ${GROUPE}`, annuaire);
    annuaire.correspondances = [];

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la correspondance" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cette correspondance n'existe plus.");
  });

  it("pagine les correspondances par dix et annonce une lecture refusée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const annuaire = new AnnuaireMemoire();
    annuaire.correspondances = Array.from({ length: 11 }, (_, rang) => ({ id: `g-${String(rang)}`, groupe: `CN=G${String(rang)},DC=t`, roleId: "r-1" }));
    annuaire.listerPlages = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    rendre(annuaire);
    const section = (await screen.findByRole("heading", { level: 2, name: "Groupes de l'annuaire et rôles" })).closest("section") ?? document.body;
    await within(section).findByRole("cell", { name: "CN=G0,DC=t" });

    // Act
    await utilisateur.click(within(section).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(section).findByRole("cell", { name: "CN=G10,DC=t" })).toBeInTheDocument();
    const plages = (screen.getByRole("heading", { level: 2, name: "Plages du réseau interne" })).closest("section") ?? document.body;
    expect(await within(plages).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce une lecture refusée des correspondances", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.listerCorrespondances = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));

    // Act
    rendre(annuaire);

    // Assert
    const section = (await screen.findByRole("heading", { level: 2, name: "Groupes de l'annuaire et rôles" })).closest("section") ?? document.body;
    expect(await within(section).findByRole("alert")).toBeInTheDocument();
  });
});

describe("PageAnnuaire : plages du réseau interne (VM-06, CA-7)", () => {
  it("refuse une plage trop large sous son champ, puis ajoute une plage valide", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Ajouter une plage");
    expect(within(modale()).getByLabelText("Plage (CIDR)")).toHaveAccessibleDescription(/Notation CIDR/u);
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Plage (CIDR)"), "0.0.0.0/0");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la plage" }));
    expect(await within(modale()).findByText("Plage trop large : au plus large /8 en IPv4 et /16 en IPv6.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale()).getByLabelText("Plage (CIDR)"));
    await utilisateur.type(within(modale()).getByLabelText("Plage (CIDR)"), "10.20.0.0/16");
    await utilisateur.type(within(modale()).getByLabelText("Libellé"), "Hôpital");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la plage" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "10.20.0.0/16" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Hôpital" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("refuse une plage mal formée et une plage déjà déclarée", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.plages = [{ id: "p-1", plage: "10.0.0.0/8", libelle: "Interne" }];
    const { utilisateur } = await ouvrir("Ajouter une plage", annuaire);
    await utilisateur.type(within(modale()).getByLabelText("Plage (CIDR)"), "réseau");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la plage" }));
    expect(await within(modale()).findByText(/Saisissez une plage CIDR valide/u)).toBeInTheDocument();
    await utilisateur.clear(within(modale()).getByLabelText("Plage (CIDR)"));
    await utilisateur.type(within(modale()).getByLabelText("Plage (CIDR)"), "10.0.0.0/8");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la plage" }));

    // Assert
    expect(await within(modale()).findByText("Cette plage est déjà déclarée.")).toBeInTheDocument();
  });

  it("retire une plage après confirmation", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.plages = [{ id: "p-1", plage: "10.0.0.0/8", libelle: "Interne" }];
    const { utilisateur, container } = await ouvrir("Retirer la plage 10.0.0.0/8", annuaire);
    expect(within(modale()).getByText(/le second facteur sera exigé dès la prochaine connexion/u)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la plage" }));

    // Assert
    expect(await screen.findByText("Aucune plage déclarée : le second facteur est exigé partout.")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("ferme la confirmation sans rien retirer", async () => {
    // Arrange
    const annuaire = new AnnuaireMemoire();
    annuaire.plages = [{ id: "p-1", plage: "10.0.0.0/8", libelle: "Interne" }];
    const { utilisateur } = await ouvrir("Retirer la plage 10.0.0.0/8", annuaire);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Annuler" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(annuaire.plages).toHaveLength(1);
  });
});
