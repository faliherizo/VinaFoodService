import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { permissionsInventaire } from "../../../test/donneesInventaire";
import { ParametresSynchronisationMemoire } from "../../../test/ParametresSynchronisationMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/synchronisation";

function rendre(parametresSynchronisation = new ParametresSynchronisationMemoire()) {
  return rendreRoute(CHEMIN, { configuration: permissionsInventaire("synchronisation.parametrer"), parametresSynchronisation });
}

async function saisir(duree: string) {
  const utilisateur = userEvent.setup();
  const champ = await screen.findByLabelText("Durée de vie hors ligne (heures)");
  await utilisateur.clear(champ);
  if (duree !== "") await utilisateur.type(champ, duree);
  await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la durée" }));
  return utilisateur;
}

describe("PageParametresSynchronisation (VF-40)", () => {
  it("présente la durée courante et ses bornes, sans violation d'accessibilité", async () => {
    // Act
    const { container } = rendre();

    // Assert
    expect(await screen.findByLabelText("Durée de vie hors ligne (heures)")).toHaveValue(72);
    expect(screen.getByText("Entre 1 et 720 heures.")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Durée hors ligne" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre une nouvelle durée sur la version lue", async () => {
    // Arrange
    const memoire = new ParametresSynchronisationMemoire();
    rendre(memoire);

    // Act
    await saisir("48");

    // Assert
    expect(await screen.findByRole("status")).toHaveTextContent("Durée hors ligne enregistrée.");
    expect(memoire.remplacements).toEqual([{ duree: "48", version: 0 }]);
  });

  it.each(["", "0", "721"])("refuse la durée « %s » sous son champ", async (duree) => {
    // Arrange
    const { container } = rendre();

    // Act
    await saisir(duree);

    // Assert
    const champ = screen.getByLabelText("Durée de vie hors ligne (heures)");
    expect(await screen.findByText(/Indiquez une durée entière/)).toBeInTheDocument();
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme l'auteur d'un conflit, recharge la version courante et conserve la saisie", async () => {
    // Arrange
    const memoire = new ParametresSynchronisationMemoire();
    rendre(memoire);
    await screen.findByLabelText("Durée de vie hors ligne (heures)");
    memoire.remplacerAilleurs(24);
    const utilisateur = await saisir("48");
    expect(await screen.findByRole("alert")).toHaveTextContent("Autre personne");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await screen.findByText(/Version courante rechargée : 24 heures/)).toBeInTheDocument();
    expect(screen.getByLabelText("Durée de vie hors ligne (heures)")).toHaveValue(48);
  });

  it("enregistre la saisie conservée sur la version rechargée", async () => {
    // Arrange
    const memoire = new ParametresSynchronisationMemoire();
    rendre(memoire);
    await screen.findByLabelText("Durée de vie hors ligne (heures)");
    memoire.remplacerAilleurs(24);
    const utilisateur = await saisir("48");
    await utilisateur.click(await screen.findByRole("button", { name: "Recharger la version courante" }));
    await screen.findByText(/Version courante rechargée/);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la durée" }));

    // Assert
    expect(await screen.findByText("Durée hors ligne enregistrée.")).toBeInTheDocument();
    expect(memoire.remplacements.at(-1)).toEqual({ duree: "48", version: 1 });
  });

  it("annonce une erreur d'enregistrement qui ne vise aucun champ", async () => {
    // Arrange
    const memoire = new ParametresSynchronisationMemoire();
    memoire.remplacerParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendre(memoire);

    // Act
    await saisir("48");

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des paramètres", async () => {
    // Arrange
    const memoire = new ParametresSynchronisationMemoire();
    memoire.lireParametres = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    rendre(memoire);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
