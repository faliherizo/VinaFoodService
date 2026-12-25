import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { ParametresCout } from "../../domaine/modele/Composition";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MenuMemoire, type ContenuMenu } from "../../../test/MenuMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/regles";
const CONFLIT = new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });

function avec(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function menu(contenu: ContenuMenu = {}): MenuMemoire {
  return new MenuMemoire([], { references: { typesSite: [], typesRepas: [], familles: [], typesPlat: [] }, strategies: [], regles: [], mets: [], ...contenu });
}

/** Doublure dont le remplacement de la stratégie répond par un conflit de version. */
class MenuEnConflit extends MenuMemoire {
  override remplacerParametresCout(): Promise<void> {
    return Promise.reject(CONFLIT);
  }
}

/** Doublure dont la lecture de la stratégie échoue. */
class MenuSansParametres extends MenuMemoire {
  override lireParametresCout(): Promise<ParametresCout> {
    return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
  }
}

function carte(): HTMLElement {
  return screen.getByRole("region", { name: "Coût par convive" });
}

describe("PageRegles — coût par convive (VF-89)", () => {
  it("enregistre la stratégie du coût par convive sur la version lue, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    const { container } = rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.configurer") });
    const liste = await within(await screen.findByRole("region", { name: "Coût par convive" })).findByLabelText("Stratégie");
    expect(within(carte()).getByRole("button", { name: "Enregistrer la stratégie" })).toBeDisabled();
    await utilisateur.selectOptions(liste, "Popularité observée");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Enregistrer la stratégie" }));

    // Assert
    expect(await within(carte()).findByText("Stratégie enregistrée.")).toBeInTheDocument();
    expect(doublure.parametresCout).toMatchObject({ strategie: "popularite-observee", version: 1 });
    expect(carte()).toHaveTextContent("Chaque choix d'un repas compte selon la popularité observée");
    expect(await violations(container)).toEqual([]);
  });

  it("présente la stratégie en lecture sans menu.configurer", async () => {
    // Arrange
    const contenu: ContenuMenu = { parametresCout: { strategie: "popularite-observee", version: 2, appliquee: "popularite-observee",
      strategies: ["parts-egales", "popularite-observee"] } };

    // Act
    rendreRoute(CHEMIN, { menu: menu(contenu), configuration: avec() });

    // Assert
    const liste = await within(await screen.findByRole("region", { name: "Coût par convive" })).findByLabelText("Stratégie");
    expect(liste).toBeDisabled();
    expect(liste).toHaveValue("popularite-observee");
    expect(carte()).toHaveTextContent("Seule une personne qui configure le menu sur tout le tenant peut la changer.");
    expect(within(carte()).queryByRole("button", { name: "Enregistrer la stratégie" })).not.toBeInTheDocument();
  });

  it("annonce un conflit de version et conserve la saisie après rechargement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { menu: new MenuEnConflit([], { references: { typesSite: [], typesRepas: [], familles: [], typesPlat: [] } }),
      configuration: avec("menu.configurer") });
    const liste = await within(await screen.findByRole("region", { name: "Coût par convive" })).findByLabelText("Stratégie");
    await utilisateur.selectOptions(liste, "Popularité observée");
    await utilisateur.click(within(carte()).getByRole("button", { name: "Enregistrer la stratégie" }));

    // Act
    await utilisateur.click(await within(carte()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => expect(within(carte()).queryByRole("alert")).not.toBeInTheDocument());
    expect(liste).toHaveValue("popularite-observee");
  });

  it("annonce l'échec de la lecture de la stratégie", async () => {
    // Arrange
    const doublure = new MenuSansParametres([], { references: { typesSite: [], typesRepas: [], familles: [], typesPlat: [] } });

    // Act
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.configurer") });

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Coût par convive" })).findByRole("alert")).toBeInTheDocument();
  });

  it("refuse une stratégie qui n'est plus offerte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = menu();
    rendreRoute(CHEMIN, { menu: doublure, configuration: avec("menu.configurer") });
    const liste = await within(await screen.findByRole("region", { name: "Coût par convive" })).findByLabelText("Stratégie");
    doublure.parametresCout = { ...doublure.parametresCout, strategies: ["parts-egales"] };
    await utilisateur.selectOptions(liste, "Popularité observée");

    // Act
    await utilisateur.click(within(carte()).getByRole("button", { name: "Enregistrer la stratégie" }));

    // Assert
    expect(await within(carte()).findByRole("alert")).toBeInTheDocument();
  });
});
