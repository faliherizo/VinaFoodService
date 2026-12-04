import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Installation, Region } from "../../domaine/modele/Installation";
import { violations } from "../../../test/accessibilite";
import { OrganisationMemoire } from "../../../test/OrganisationMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/installations";
const NORD: Region = { id: "r-nord", code: "NORD", nom: "Nord" };
const CAMP: Installation = { id: "i-camp", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: null, regionId: "r-nord", fuseau: "America/Toronto", capacite: 240, version: 0 };
const FERME: Installation = { ...CAMP, id: "i-ferme", code: "CAF-SUD", activeAu: "2026-01-01", estActive: false };

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(organisation = new OrganisationMemoire([CAMP], { regions: [NORD] })) {
  const utilisateur = userEvent.setup();
  const { container } = rendreRoute(CHEMIN, { organisation });
  await utilisateur.click(await screen.findByRole("button", { name: "Modifier CAMP-NORD" }));
  await within(within(modale()).getByLabelText("Région (facultatif)")).findByRole("option", { name: "NORD — Nord" });
  return { utilisateur, container, organisation };
}

async function remplacerNom(utilisateur: ReturnType<typeof userEvent.setup>, nom: string): Promise<void> {
  await utilisateur.clear(within(modale()).getByLabelText("Nom"));
  await utilisateur.type(within(modale()).getByLabelText("Nom"), nom);
}

function enregistrer(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  return utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les modifications" }));
}

describe("ModaleModificationInstallation", () => {
  it("préremplit le réglage enregistré du site, sans violation", async () => {
    // Act
    const { container } = await ouvrir();

    // Assert
    expect(within(modale()).getByRole("heading", { name: "Modifier le site CAMP-NORD" })).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Nom")).toHaveValue("Camp Nord");
    expect(within(modale()).getByLabelText("Région (facultatif)")).toHaveValue("r-nord");
    expect(within(modale()).getByLabelText("Fuseau horaire")).toHaveValue("America/Toronto");
    expect(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)")).toHaveValue(240);
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre le nouveau réglage, retire la région et la capacité, puis ferme la modale", async () => {
    // Arrange
    const { utilisateur } = await ouvrir();
    await remplacerNom(utilisateur, "Camp Nord II");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Région (facultatif)"), "Aucune région");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Fuseau horaire"), "America/Vancouver");
    await utilisateur.clear(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"));

    // Act
    await enregistrer(utilisateur);

    // Assert
    const ligne = await screen.findByRole("row", { name: /CAMP-NORD — Camp Nord II/ });
    expect(ligne).toHaveTextContent("Hors régionAmerica/VancouverCapacité non précisée");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous chaque champ ce qu'il faut corriger, sans violation", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir();
    await remplacerNom(utilisateur, "C");
    await utilisateur.clear(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"));
    await utilisateur.type(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"), "0");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await within(modale()).findByLabelText("Nom")).toHaveAccessibleDescription("Saisissez un nom de 2 à 150 caractères.");
    expect(within(modale()).getByLabelText("Capacité (couverts par repas, facultatif)"))
      .toHaveAccessibleDescription(/Saisissez une capacité entière de 1 à 100 000 couverts\./);
    expect(await violations(container)).toEqual([]);
  });

  it("modifie un site hors région quand la liste des régions est indisponible", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const organisation = new OrganisationMemoire([{ ...CAMP, regionId: null }]);
    organisation.listerRegions = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { organisation });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier CAMP-NORD" }));
    expect(within(modale()).getByLabelText("Région (facultatif)")).toHaveValue("");
    await remplacerNom(utilisateur, "Camp Nord II");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await screen.findByRole("cell", { name: "CAMP-NORD — Camp Nord II" })).toBeInTheDocument();
  });

  it("n'offre aucune modification d'un site fermé", async () => {
    // Act
    rendreRoute(CHEMIN, { organisation: new OrganisationMemoire([CAMP, FERME]) });

    // Assert
    expect(await screen.findByRole("button", { name: "Modifier CAMP-NORD" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier CAF-SUD" })).not.toBeInTheDocument();
  });

  it("annonce le refus d'un site fermé entre-temps", async () => {
    // Arrange
    const { utilisateur, organisation } = await ouvrir();
    await organisation.fermerInstallation(CAMP.id, "2027-01-01");

    // Act
    await enregistrer(utilisateur);

    // Assert
    expect(await within(modale()).findByRole("alert"))
      .toHaveTextContent("Ce site est fermé : il n'accepte plus de modification ni de nouveau lieu de stockage.");
  });

  it("nomme l'auteur de la version courante lors d'une modification concurrente, sans effacer la saisie (ADR 0040)", async () => {
    // Arrange
    const { utilisateur, container, organisation } = await ouvrir();
    organisation.modifierParAutrui(CAMP.id, "Camp Boréal", "Alice Tremblay", "2026-11-27T14:03:00Z");
    await remplacerNom(utilisateur, "Camp Nord II");

    // Act
    await enregistrer(utilisateur);

    // Assert
    const alerte = await within(modale()).findByRole("alert");
    expect(alerte).toHaveTextContent(/Alice Tremblay a enregistré une autre version le 27 novembre 2026/);
    expect(within(modale()).getByLabelText("Nom")).toHaveValue("Camp Nord II");
    expect(await violations(container)).toEqual([]);
  });

  it("recharge la version courante, la rappelle avec le focus, puis enregistre la saisie dessus (ADR 0040)", async () => {
    // Arrange
    const { utilisateur, container, organisation } = await ouvrir();
    organisation.modifierParAutrui(CAMP.id, "Camp Boréal", "Alice Tremblay", "2026-11-27T14:03:00Z");
    await remplacerNom(utilisateur, "Camp Nord II");
    await enregistrer(utilisateur);

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    const rappel = await within(modale()).findByText("Version courante : « Camp Boréal », NORD — Nord, fuseau America/Toronto, 240 couverts.");
    expect(rappel.parentElement).toHaveFocus();
    expect(within(modale()).getByLabelText("Nom")).toHaveValue("Camp Nord II");
    expect(await violations(container)).toEqual([]);
    await enregistrer(utilisateur);
    expect(await screen.findByRole("cell", { name: "CAMP-NORD — Camp Nord II" })).toBeInTheDocument();
  });

  it("rappelle une version courante hors région et sans capacité", async () => {
    // Arrange
    const organisation = new OrganisationMemoire([{ ...CAMP, regionId: null, capacite: null }], { regions: [NORD] });
    const { utilisateur } = await ouvrir(organisation);
    organisation.modifierParAutrui(CAMP.id, "Camp Boréal", "Alice Tremblay", "2026-11-27T14:03:00Z");
    await enregistrer(utilisateur);

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Version courante : « Camp Boréal », hors région, fuseau America/Toronto, capacité non précisée."))
      .toBeInTheDocument();
  });

  it("annonce l'échec de la relecture de la version courante", async () => {
    // Arrange
    const { utilisateur, organisation } = await ouvrir();
    organisation.modifierParAutrui(CAMP.id, "Camp Boréal", "Alice Tremblay", "2026-11-27T14:03:00Z");
    organisation.echouerRelecture(new ErreurApi(403, "commun.securite.acces-refuse"));
    await enregistrer(utilisateur);

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });
});
