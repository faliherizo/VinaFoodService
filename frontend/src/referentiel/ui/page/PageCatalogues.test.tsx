import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { CataloguesMemoire } from "../../../test/CataloguesMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";

const CHEMIN = "/administration/catalogues";
const ALLERGENES: Catalogue = { id: "c-allergenes", code: "allergene", libelles: { "fr-CA": "Allergènes", "en-CA": "Allergens" },
  version: 0 };

function valeur(code: string, ordre: number, retrait: string | null = null, estSuspendue = false): ValeurCatalogue {
  return { id: `v-${code}`, catalogueId: ALLERGENES.id, code, libelles: { "fr-CA": `Libellé ${code}` }, ordre, effetDu: "2020-01-01",
    effetAu: retrait, estEnVigueur: retrait === null && !estSuspendue, estSuspendue };
}

const SESAME = valeur("SESAME", 1);
const GLUTEN = valeur("GLUTEN", 2);
const CREVETTE = valeur("CREVETTE", 3, "2025-01-01");
const LAIT = valeur("LAIT", 4, null, true);

function memoire(valeurs: readonly ValeurCatalogue[] = [SESAME]): CataloguesMemoire {
  return new CataloguesMemoire([ALLERGENES], valeurs);
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(nom: string, catalogues: CataloguesMemoire = memoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { catalogues });
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

describe("PageCatalogues", () => {
  it("liste les catalogues du tenant avec leurs actions", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { catalogues: memoire() });

    // Assert
    expect(await screen.findByRole("cell", { name: "allergene — Allergènes" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Valeurs de allergene" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Correspondances de allergene" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucun catalogue n'est configuré", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun catalogue n'est configuré pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { catalogues: new CataloguesMemoire([], [], new ErreurApi(403, "commun.securite.acces-refuse")) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("crée un catalogue dont le code est normalisé, puis l'affiche", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouveau catalogue");
    await utilisateur.type(within(modale()).getByLabelText("Code"), " Type-Preparation ");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Types de préparation");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le catalogue" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "type-preparation — Types de préparation" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous chaque champ du catalogue ce qu'il faut corriger", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Nouveau catalogue");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le catalogue" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(within(modale()).getByLabelText("Code")).toHaveAccessibleDescription(expect.stringContaining("Saisissez un code de 1 à 40"));
    expect(within(modale()).getByLabelText("Libellé français")).toHaveAccessibleDescription("Saisissez le libellé français.");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un code de catalogue déjà utilisé", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouveau catalogue");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "allergene");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Allergènes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le catalogue" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de catalogue est déjà utilisé.");
  });

  it("liste les valeurs, retirées comprises, avec leur période et leur état", async () => {
    // Act
    const { container } = await ouvrir("Valeurs de allergene", memoire([SESAME, CREVETTE]));

    // Assert
    const [, sesame, crevette] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sesame).toHaveTextContent("SESAME — Libellé SESAME1Depuis le 2020-01-01En vigueurModifier SESAMESuspendre SESAMERetirer SESAME");
    expect(crevette).toHaveTextContent("CREVETTE — Libellé CREVETTE3Du 2020-01-01 jusqu'au 2025-01-01 (exclu)Hors vigueurModifier CREVETTE");
    expect(within(modale()).queryByRole("button", { name: "Retirer CREVETTE" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("pagine les valeurs du catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene", memoire([SESAME, GLUTEN, CREVETTE]));
    await within(modale()).findByRole("table");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(modale()).findByRole("cell", { name: "CREVETTE — Libellé CREVETTE" })).toBeInTheDocument();
    expect(within(modale()).getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("indique un catalogue sans valeur", async () => {
    // Act
    await ouvrir("Valeurs de allergene", memoire([]));

    // Assert
    expect(await within(modale()).findByText("Aucune valeur dans ce catalogue.")).toBeInTheDocument();
  });

  it("annonce une erreur de lecture des valeurs", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.listerValeurs = () => Promise.reject(new ErreurApi(404, "referentiel.catalogue.introuvable"));

    // Act
    await ouvrir("Valeurs de allergene", catalogues);

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce catalogue est introuvable.");
  });

  it("ajoute une valeur au catalogue et vide le formulaire", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene", memoire([]));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "gluten");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Gluten de blé");
    await utilisateur.type(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"), "4");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la valeur" }));

    // Assert
    expect(await within(modale()).findByRole("cell", { name: "GLUTEN — Gluten de blé" })).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Code")).toHaveValue("");
  });

  it("refuse une valeur dont le code est déjà dans le catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "SESAME");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "SESAME");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la valeur" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de valeur est déjà utilisé dans le catalogue.");
  });

  it("retire une valeur puis revient aux valeurs du catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer SESAME" }));
    await utilisateur.type(within(modale()).getByLabelText("Date de retrait"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la valeur" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Valeurs de allergene" })).toBeInTheDocument();
    expect(await within(modale()).findByText("Du 2020-01-01 jusqu'au 2026-01-01 (exclu)")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Retirer SESAME" })).not.toBeInTheDocument();
  });

  it("exige une date pour retirer une valeur", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de allergene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer SESAME" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la valeur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez la date de retrait.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique un catalogue sans correspondance", async () => {
    // Act
    await ouvrir("Correspondances de allergene");

    // Assert
    expect(await within(modale()).findByText("Aucune correspondance dans ce catalogue.")).toBeInTheDocument();
  });

  it("crée une correspondance vers une valeur en vigueur, puis l'affiche", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Correspondances de allergene", memoire([SESAME, CREVETTE]));
    await utilisateur.type(within(modale()).getByLabelText("Système source"), "fourn-a");
    await utilisateur.type(within(modale()).getByLabelText("Code source"), "SES-1");
    const cible = within(modale()).getByLabelText("Valeur du catalogue");
    await within(cible).findByRole("option", { name: "SESAME — Libellé SESAME" });
    await utilisateur.selectOptions(cible, "SESAME — Libellé SESAME");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    const [, ligne] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(ligne).toHaveTextContent("FOURN-A : SES-1SESAMEDepuis le 2026-11-10En vigueur");
    expect(within(cible).queryByRole("option", { name: "CREVETTE — Libellé CREVETTE" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("explique une cible manquante sous la liste des valeurs", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Correspondances de allergene");
    await utilisateur.type(within(modale()).getByLabelText("Système source"), "FOURN-A");
    await utilisateur.type(within(modale()).getByLabelText("Code source"), "SES-1");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    const cible = within(modale()).getByLabelText("Valeur du catalogue");
    expect(await within(modale()).findByText("Choisissez la valeur du catalogue.")).toBeInTheDocument();
    expect(cible).toHaveAttribute("aria-invalid", "true");
  });

  it("garde dans l'historique une correspondance remplacée, hors vigueur", async () => {
    // Arrange
    const remplacee = { id: "k-1", catalogueId: ALLERGENES.id, systemeSource: "FOURN-A", codeSource: "SES-1", valeurId: SESAME.id,
      codeValeur: "SESAME", effetDu: "2020-01-01", effetAu: "2026-01-01", estEnVigueur: false };

    // Act
    await ouvrir("Correspondances de allergene", new CataloguesMemoire([ALLERGENES], [SESAME], undefined, [remplacee]));

    // Assert
    const [, ligne] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(ligne).toHaveTextContent("FOURN-A : SES-1SESAMEDu 2020-01-01 jusqu'au 2026-01-01 (exclu)Hors vigueur");
  });

  it("annonce une erreur de lecture des correspondances", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.listerCorrespondances = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    await ouvrir("Correspondances de allergene", catalogues);

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite.");
  });

  it("ferme la modale sans rien enregistrer", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouveau catalogue");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("affiche les catalogues en anglais", async () => {
    // Act
    rendreRoute(CHEMIN, { catalogues: memoire(), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("cell", { name: "allergene — Allergens" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Mappings of allergene" })).toBeInTheDocument();
  });

  it("préremplit les libellés du catalogue à modifier, sans violation", async () => {
    // Act
    const { container } = await ouvrir("Modifier allergene");

    // Assert
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("Allergènes");
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("Allergens");
    expect(await violations(container)).toEqual([]);
  });

  it("modifie les libellés d'un catalogue sans changer son code (MT-04 bis, CA-1)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Modifier allergene");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Allergènes alimentaires");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "allergene — Allergènes alimentaires" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous le champ un libellé français manquant (MT-04 bis, CA-2)", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier allergene");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(within(modale()).getByLabelText("Libellé français")).toHaveAccessibleDescription("Saisissez le libellé français.");
    expect(await violations(container)).toEqual([]);
  });

  it("nomme l'auteur et l'heure de la version courante lors d'une édition concurrente, sans violation (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur, container } = await ouvrir("Modifier allergene", catalogues);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Allergènes alimentaires");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    const alerte = await within(modale()).findByRole("alert");
    expect(alerte).toHaveTextContent("Modifié entre-temps par une autre personne");
    expect(alerte).toHaveTextContent(/Dre Alice Tremblay a enregistré une autre version le 27 novembre 2026/);
    expect(alerte).toHaveTextContent("Votre saisie est conservée.");
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("Allergènes alimentaires");
    expect(await violations(container)).toEqual([]);
  });

  it("recharge la version courante sans effacer la saisie, sans violation (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur, container } = await ouvrir("Modifier allergene", catalogues);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.type(within(modale()).getByLabelText("Libellé anglais (facultatif)"), " (mine)");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    const rappel = await within(modale()).findByText("Version courante — libellé français : Allergènes révisés ; libellé anglais : (aucun)");
    expect(within(modale()).getByRole("status")).toContainElement(rappel);
    expect(rappel.parentElement).toHaveFocus();
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("Allergens (mine)");
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre la saisie sur la version rechargée (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier allergene", catalogues);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Allergènes alimentaires");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "allergene — Allergènes alimentaires" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("efface le rappel de la version rechargée lors d'un second conflit (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier allergene", catalogues);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes encore révisés", "Bob Gagnon", "2026-11-27T15:10:00Z");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent(/Bob Gagnon a enregistré une autre version/);
    expect(within(modale()).getByRole("status")).toBeEmptyDOMElement();
  });

  it("annonce l'échec de la relecture de la version courante (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier allergene", catalogues);
    catalogues.modifierParAutrui(ALLERGENES.id, "Allergènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    catalogues.echouerRelecture(new ErreurApi(403, "commun.securite.acces-refuse"));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });

  it("préremplit l'ordre de la valeur à modifier, sans violation", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de allergene");

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SESAME" }));

    // Assert
    expect(within(modale()).getByLabelText("Ordre d'affichage (facultatif)")).toHaveValue("1");
    expect(await violations(container)).toEqual([]);
  });

  it("modifie le libellé et l'ordre d'une valeur puis revient aux valeurs (MT-04 bis, CA-7)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SESAME" }));
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Graines de sésame");
    await utilisateur.clear(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"));
    await utilisateur.type(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"), "5");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la valeur" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Valeurs de allergene" })).toBeInTheDocument();
    const [, sesame] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sesame).toHaveTextContent("SESAME — Graines de sésame5");
  });

  it("refuse une valeur modifiée sans libellé français", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SESAME" }));
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la valeur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez le libellé français.")).toBeInTheDocument();
  });

  it("suspend une valeur, affichée « Suspendue » et retirée des cibles proposées (MT-04 bis, CA-3)", async () => {
    // Arrange
    const catalogues = memoire([SESAME, GLUTEN]);
    const { utilisateur, container } = await ouvrir("Valeurs de allergene", catalogues);
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SESAME" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Suspendre SESAME" }));

    // Assert
    const [, sesame] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sesame).toHaveTextContent("SuspendueModifier SESAMERéactiver SESAMERetirer SESAME");
    expect(await catalogues.listerValeursEnVigueur(ALLERGENES.id)).toEqual([GLUTEN]);
    expect(await violations(container)).toEqual([]);
  });

  it("explique l'effet d'une suspension avant de la confirmer, sans violation", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de allergene");

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SESAME" }));

    // Assert
    expect(within(modale()).getByRole("heading", { name: "Suspendre la valeur SESAME" })).toBeInTheDocument();
    expect(within(modale()).getByText(/Les données qui l'emploient déjà restent intactes/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("réactive une valeur suspendue (MT-04 bis, CA-5)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de allergene", memoire([LAIT]));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Réactiver LAIT" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Réactiver LAIT" }));

    // Assert
    const [, lait] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(lait).toHaveTextContent("En vigueurModifier LAITSuspendre LAIT");
  });

  it("explique le refus d'une suspension (MT-04 bis, CA-6)", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.changerDisponibilite = () => Promise.reject(new ErreurApi(422, "referentiel.valeur.deja-suspendue"));
    const { utilisateur, container } = await ouvrir("Valeurs de allergene", catalogues);
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SESAME" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Suspendre SESAME" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cette valeur est déjà suspendue.");
    expect(await violations(container)).toEqual([]);
  });

  it("ne propose ni suspension ni réactivation d'une valeur retirée", async () => {
    // Act
    await ouvrir("Valeurs de allergene", memoire([CREVETTE]));

    // Assert
    await within(modale()).findByRole("table");
    expect(within(modale()).queryByRole("button", { name: "Suspendre CREVETTE" })).not.toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Réactiver CREVETTE" })).not.toBeInTheDocument();
  });

  it("affiche l'état suspendu et ses actions en anglais", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { catalogues: memoire([LAIT]), langue: "en-CA" });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Values of allergene" }));

    // Assert
    const [, lait] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(lait).toHaveTextContent("SuspendedEdit LAITReactivate LAIT");
  });
});
