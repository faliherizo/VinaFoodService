import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { releveDu, RelevesLicencesMemoire } from "../../../test/RelevesLicencesMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/licences";

function administratrice(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "licences.lire"];
  return configuration;
}

/** Relevés du 1er au n-ième jour de mars 2026, un utilisateur de plus chaque jour. */
function historique(jours: number): RelevesLicencesMemoire {
  const licences = new RelevesLicencesMemoire();
  licences.historique = Array.from({ length: jours }, (_, indice) => releveDu(`2026-03-${String(indice + 1).padStart(2, "0")}`, 40 + indice));
  return licences;
}

function rendre(licences: RelevesLicencesMemoire, langue?: string) {
  return rendreRoute(CHEMIN, { licences, configuration: administratrice(), ...(langue === undefined ? {} : { langue }) });
}

function tableau(): HTMLElement {
  return screen.getByRole("table", { name: "Relevés quotidiens des licences, du plus récent au plus ancien" });
}

describe("PageLicences (VF-32)", () => {
  it("montre le dernier relevé puis l'historique, le plus récent d'abord (CA-8)", async () => {
    // Act
    const { container } = rendre(historique(3));

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Dernier relevé : 3 mars 2026" })).toBeInTheDocument();
    const releves = within(await screen.findByRole("table"));
    expect(releves.getAllByRole("rowheader")).toHaveLength(3);
    expect(releves.getAllByRole("rowheader")[0]).toHaveTextContent("3 mars 2026");
    expect(releves.getAllByRole("cell")[0]).toHaveTextContent("42");
    expect(screen.getByLabelText("Jours des relevés")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'absence de relevé, sans dernier relevé", async () => {
    // Act
    const { container } = rendre(new RelevesLicencesMemoire());

    // Assert
    expect(await screen.findByText("Aucun relevé pour cette période.")).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: /Dernier relevé/ })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre entre deux jours inclus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(historique(5));
    await screen.findByRole("table");
    await utilisateur.type(screen.getByLabelText("Du"), "2026-03-02");
    await utilisateur.type(screen.getByLabelText("Au"), "2026-03-03");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    expect(await screen.findByRole("rowheader", { name: "2 mars 2026" })).toBeInTheDocument();
    expect(within(tableau()).getAllByRole("rowheader").map((jour) => jour.textContent)).toEqual(["3 mars 2026", "2 mars 2026"]);
  });

  it("dit quoi corriger quand le premier jour suit le dernier", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(historique(2));
    await screen.findByRole("table");
    await utilisateur.type(screen.getByLabelText("Du"), "2026-03-05");
    await utilisateur.type(screen.getByLabelText("Au"), "2026-03-01");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.getByLabelText("Du")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByText("Le premier jour doit précéder le dernier jour : corrigez « Du » ou « Au ».")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("passe à la page suivante de l'historique", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(historique(25));
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("rowheader", { name: "5 mars 2026" })).toBeInTheDocument();
    expect(within(tableau()).getAllByRole("rowheader")).toHaveLength(5);
  });

  it("annonce un refus du serveur", async () => {
    // Arrange
    const licences = historique(1);
    licences.estRefuse = true;

    // Act
    rendre(licences);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("parle anglais en en-CA", async () => {
    // Act
    rendre(historique(1), "en-CA");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Licences and usage" })).toBeInTheDocument();
    expect(await screen.findByRole("columnheader", { name: "Active users" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Show" })).toBeInTheDocument();
  });
});
