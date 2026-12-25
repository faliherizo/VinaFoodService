import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import type { Site } from "../../domaine/modele/Commande";
import { ApprovisionnementMemoire } from "../../../test/ApprovisionnementMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { BROUILLON, EN_COURS, ENVOYEE, LAC, NORD } from "../../../test/donneesApprovisionnement";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/approvisionnement/receptions";
const FOURNISSEURS = [{ id: "f-nord", nom: "Distribution Nord" }];
const AUTRE = { ...ENVOYEE, id: "c-3", numero: "C-2026-0003", siteId: "s-lac", fournisseurId: "f-lac", site: "", fournisseur: "" };

function avec(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "approvisionnement.lire"];
  return configuration;
}

function doublure(contenu: ConstructorParameters<typeof ApprovisionnementMemoire>[0] = {}): ApprovisionnementMemoire {
  return new ApprovisionnementMemoire({ sites: [NORD, LAC], fournisseurs: FOURNISSEURS, commandes: [BROUILLON, ENVOYEE, AUTRE],
    receptions: [{ ...EN_COURS, commande: AUTRE }], ...contenu });
}

class SitesIllisibles extends ApprovisionnementMemoire {
  override listerSites(): Promise<readonly Site[]> {
    return Promise.reject(new ErreurApi(503, "commun.service.indisponible"));
  }
}

describe("PageReceptions", () => {
  it("liste les commandes envoyées avec l'état de leur réception, et mène à leur réception", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { approvisionnement: doublure(), configuration: avec() });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Commandes envoyées et état de leur réception" });
    expect(within(tableau).getByRole("row", { name: /C-2026-0002/ })).toHaveTextContent(/Distribution NordCamp Nord7 décembre 2026\s*110,90\s\$À recevoir/);
    expect(within(tableau).getByRole("row", { name: /C-2026-0003/ })).toHaveTextContent(/C-2026-0003InconnuInconnu.*En cours/);
    expect(within(tableau).queryByRole("row", { name: /C-2026-0001/ })).not.toBeInTheDocument();
    expect(within(tableau).getByRole("link", { name: "C-2026-0002" })).toHaveAttribute("href", "/approvisionnement/receptions/c-2");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un reliquat attendu et un reliquat soldé (VF-91)", async () => {
    // Arrange
    const attestee = { ...EN_COURS, etat: "ATTESTEE" as const, attestee: { par: "Alex Morin", le: "2026-12-07T15:00:00Z" } };
    const approvisionnement = doublure({ receptions: [{ ...attestee, reliquat: "ATTENDU" }, { ...attestee, commande: AUTRE, reliquat: "SOLDE" }] });

    // Act
    const { container } = rendreRoute(CHEMIN, { approvisionnement, configuration: avec() });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Commandes envoyées et état de leur réception" });
    expect(within(tableau).getByRole("row", { name: /C-2026-0002/ })).toHaveTextContent(/Reliquat attendu$/);
    expect(within(tableau).getByRole("row", { name: /C-2026-0003/ })).toHaveTextContent(/Reliquat soldé$/);
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par site puis par fournisseur du site, et annonce une liste vide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { approvisionnement: doublure(), configuration: avec() });
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-nord");
    await utilisateur.selectOptions(screen.getByLabelText("Fournisseur"), "f-nord");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "s-lac");

    // Assert
    expect(await screen.findByRole("row", { name: /C-2026-0003/ })).toBeInTheDocument();
    expect(screen.getByLabelText("Fournisseur")).toHaveValue("");
    await utilisateur.selectOptions(screen.getByLabelText("Fournisseur"), "f-nord");
    expect(await screen.findByText("Aucune commande à recevoir.")).toBeInTheDocument();
  });

  it("annonce une liste illisible et des sites illisibles", async () => {
    // Act
    rendreRoute(CHEMIN, { approvisionnement: new SitesIllisibles({ panne: new ErreurApi(503, "commun.service.indisponible") }),
      configuration: avec() });

    // Assert
    await waitFor(() => expect(screen.getAllByRole("alert")).toHaveLength(2));
  });

  it("pagine au-delà de vingt commandes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const commandes = Array.from({ length: 21 }, (_, rang) => ({ ...ENVOYEE, id: `c-${String(rang)}`, numero: `C-2026-${String(rang).padStart(4, "0")}` }));
    rendreRoute(CHEMIN, { approvisionnement: new ApprovisionnementMemoire({ commandes }), configuration: avec() });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: /suivante/i }));

    // Assert
    expect(await screen.findByRole("link", { name: "C-2026-0020" })).toBeInTheDocument();
  });
});
