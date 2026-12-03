import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { CataloguesMemoire } from "../../../test/CataloguesMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";

const CHEMIN = "/administration/catalogues";
const PATHOGENES: Catalogue = { id: "c-path", code: "pathogene", libelles: { "fr-CA": "Pathogènes", "en-CA": "Pathogens" },
  version: 0 };

function valeur(code: string, ordre: number, retrait: string | null = null, estSuspendue = false): ValeurCatalogue {
  return { id: `v-${code}`, catalogueId: PATHOGENES.id, code, libelles: { "fr-CA": `Libellé ${code}` }, ordre, effetDu: "2020-01-01",
    effetAu: retrait, estEnVigueur: retrait === null && !estSuspendue, estSuspendue };
}

const SARM = valeur("SARM", 1);
const ERV = valeur("ERV", 2);
const EPC = valeur("EPC", 3, "2025-01-01");
const KPC = valeur("KPC", 4, null, true);

function memoire(valeurs: readonly ValeurCatalogue[] = [SARM]): CataloguesMemoire {
  return new CataloguesMemoire([PATHOGENES], valeurs);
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
    expect(await screen.findByRole("cell", { name: "pathogene — Pathogènes" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Valeurs de pathogene" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Correspondances de pathogene" })).toBeInTheDocument();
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
    await utilisateur.type(within(modale()).getByLabelText("Code"), " Type-Precaution ");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Types de précaution");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le catalogue" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "type-precaution — Types de précaution" })).toBeInTheDocument();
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
    await utilisateur.type(within(modale()).getByLabelText("Code"), "pathogene");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Pathogènes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le catalogue" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de catalogue est déjà utilisé.");
  });

  it("liste les valeurs, retirées comprises, avec leur période et leur état", async () => {
    // Act
    const { container } = await ouvrir("Valeurs de pathogene", memoire([SARM, EPC]));

    // Assert
    const [, sarm, epc] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sarm).toHaveTextContent("SARM — Libellé SARM1Depuis le 2020-01-01En vigueurModifier SARMSuspendre SARMRetirer SARM");
    expect(epc).toHaveTextContent("EPC — Libellé EPC3Du 2020-01-01 jusqu'au 2025-01-01 (exclu)Hors vigueurModifier EPC");
    expect(within(modale()).queryByRole("button", { name: "Retirer EPC" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("pagine les valeurs du catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene", memoire([SARM, ERV, EPC]));
    await within(modale()).findByRole("table");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(modale()).findByRole("cell", { name: "EPC — Libellé EPC" })).toBeInTheDocument();
    expect(within(modale()).getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("indique un catalogue sans valeur", async () => {
    // Act
    await ouvrir("Valeurs de pathogene", memoire([]));

    // Assert
    expect(await within(modale()).findByText("Aucune valeur dans ce catalogue.")).toBeInTheDocument();
  });

  it("annonce une erreur de lecture des valeurs", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.listerValeurs = () => Promise.reject(new ErreurApi(404, "referentiel.catalogue.introuvable"));

    // Act
    await ouvrir("Valeurs de pathogene", catalogues);

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce catalogue est introuvable.");
  });

  it("ajoute une valeur au catalogue et vide le formulaire", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene", memoire([]));
    await utilisateur.type(within(modale()).getByLabelText("Code"), "erv");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Entérocoque résistant");
    await utilisateur.type(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"), "4");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la valeur" }));

    // Assert
    expect(await within(modale()).findByRole("cell", { name: "ERV — Entérocoque résistant" })).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Code")).toHaveValue("");
  });

  it("refuse une valeur dont le code est déjà dans le catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "SARM");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "SARM");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la valeur" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code de valeur est déjà utilisé dans le catalogue.");
  });

  it("retire une valeur puis revient aux valeurs du catalogue", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer SARM" }));
    await utilisateur.type(within(modale()).getByLabelText("Date de retrait"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la valeur" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Valeurs de pathogene" })).toBeInTheDocument();
    expect(await within(modale()).findByText("Du 2020-01-01 jusqu'au 2026-01-01 (exclu)")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Retirer SARM" })).not.toBeInTheDocument();
  });

  it("exige une date pour retirer une valeur", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de pathogene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Retirer SARM" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer la valeur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez la date de retrait.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique un catalogue sans correspondance", async () => {
    // Act
    await ouvrir("Correspondances de pathogene");

    // Assert
    expect(await within(modale()).findByText("Aucune correspondance dans ce catalogue.")).toBeInTheDocument();
  });

  it("crée une correspondance vers une valeur en vigueur, puis l'affiche", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Correspondances de pathogene", memoire([SARM, EPC]));
    await utilisateur.type(within(modale()).getByLabelText("Système source"), "sil-p");
    await utilisateur.type(within(modale()).getByLabelText("Code source"), "MRSA");
    const cible = within(modale()).getByLabelText("Valeur du catalogue");
    await within(cible).findByRole("option", { name: "SARM — Libellé SARM" });
    await utilisateur.selectOptions(cible, "SARM — Libellé SARM");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    const [, ligne] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(ligne).toHaveTextContent("SIL-P : MRSASARMDepuis le 2026-11-10En vigueur");
    expect(within(cible).queryByRole("option", { name: "EPC — Libellé EPC" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("explique une cible manquante sous la liste des valeurs", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Correspondances de pathogene");
    await utilisateur.type(within(modale()).getByLabelText("Système source"), "SIL-P");
    await utilisateur.type(within(modale()).getByLabelText("Code source"), "MRSA");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la correspondance" }));

    // Assert
    const cible = within(modale()).getByLabelText("Valeur du catalogue");
    expect(await within(modale()).findByText("Choisissez la valeur du catalogue.")).toBeInTheDocument();
    expect(cible).toHaveAttribute("aria-invalid", "true");
  });

  it("garde dans l'historique une correspondance remplacée, hors vigueur", async () => {
    // Arrange
    const remplacee = { id: "k-1", catalogueId: PATHOGENES.id, systemeSource: "SIL-P", codeSource: "MRSA", valeurId: SARM.id,
      codeValeur: "SARM", effetDu: "2020-01-01", effetAu: "2026-01-01", estEnVigueur: false };

    // Act
    await ouvrir("Correspondances de pathogene", new CataloguesMemoire([PATHOGENES], [SARM], undefined, [remplacee]));

    // Assert
    const [, ligne] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(ligne).toHaveTextContent("SIL-P : MRSASARMDu 2020-01-01 jusqu'au 2026-01-01 (exclu)Hors vigueur");
  });

  it("annonce une erreur de lecture des correspondances", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.listerCorrespondances = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));

    // Act
    await ouvrir("Correspondances de pathogene", catalogues);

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
    expect(await screen.findByRole("cell", { name: "pathogene — Pathogens" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Mappings of pathogene" })).toBeInTheDocument();
  });

  it("préremplit les libellés du catalogue à modifier, sans violation", async () => {
    // Act
    const { container } = await ouvrir("Modifier pathogene");

    // Assert
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("Pathogènes");
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("Pathogens");
    expect(await violations(container)).toEqual([]);
  });

  it("modifie les libellés d'un catalogue sans changer son code (MT-04 bis, CA-1)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Modifier pathogene");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Organismes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "pathogene — Organismes" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous le champ un libellé français manquant (MT-04 bis, CA-2)", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier pathogene");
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
    const { utilisateur, container } = await ouvrir("Modifier pathogene", catalogues);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Organismes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    const alerte = await within(modale()).findByRole("alert");
    expect(alerte).toHaveTextContent("Modifié entre-temps par une autre personne");
    expect(alerte).toHaveTextContent(/Dre Alice Tremblay a enregistré une autre version le 27 novembre 2026/);
    expect(alerte).toHaveTextContent("Votre saisie est conservée.");
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("Organismes");
    expect(await violations(container)).toEqual([]);
  });

  it("recharge la version courante sans effacer la saisie, sans violation (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur, container } = await ouvrir("Modifier pathogene", catalogues);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.type(within(modale()).getByLabelText("Libellé anglais (facultatif)"), " (mine)");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    const rappel = await within(modale()).findByText("Version courante — libellé français : Pathogènes révisés ; libellé anglais : (aucun)");
    expect(within(modale()).getByRole("status")).toContainElement(rappel);
    expect(rappel.parentElement).toHaveFocus();
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("Pathogens (mine)");
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre la saisie sur la version rechargée (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier pathogene", catalogues);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Organismes");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "pathogene — Organismes" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("efface le rappel de la version rechargée lors d'un second conflit (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier pathogene", catalogues);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes encore révisés", "Bob Gagnon", "2026-11-27T15:10:00Z");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent(/Bob Gagnon a enregistré une autre version/);
    expect(within(modale()).getByRole("status")).toBeEmptyDOMElement();
  });

  it("annonce l'échec de la relecture de la version courante (EF-03)", async () => {
    // Arrange
    const catalogues = memoire();
    const { utilisateur } = await ouvrir("Modifier pathogene", catalogues);
    catalogues.modifierParAutrui(PATHOGENES.id, "Pathogènes révisés", "Dre Alice Tremblay", "2026-11-27T14:03:00Z");
    catalogues.echouerRelecture(new ErreurApi(403, "commun.securite.acces-refuse"));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les libellés" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });

  it("préremplit l'ordre de la valeur à modifier, sans violation", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de pathogene");

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SARM" }));

    // Assert
    expect(within(modale()).getByLabelText("Ordre d'affichage (facultatif)")).toHaveValue("1");
    expect(await violations(container)).toEqual([]);
  });

  it("modifie le libellé et l'ordre d'une valeur puis revient aux valeurs (MT-04 bis, CA-7)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SARM" }));
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Staphylocoque résistant");
    await utilisateur.clear(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"));
    await utilisateur.type(within(modale()).getByLabelText("Ordre d'affichage (facultatif)"), "5");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la valeur" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Valeurs de pathogene" })).toBeInTheDocument();
    const [, sarm] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sarm).toHaveTextContent("SARM — Staphylocoque résistant5");
  });

  it("refuse une valeur modifiée sans libellé français", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene");
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Modifier SARM" }));
    await utilisateur.clear(within(modale()).getByLabelText("Libellé français"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la valeur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez le libellé français.")).toBeInTheDocument();
  });

  it("suspend une valeur, affichée « Suspendue » et retirée des cibles proposées (MT-04 bis, CA-3)", async () => {
    // Arrange
    const catalogues = memoire([SARM, ERV]);
    const { utilisateur, container } = await ouvrir("Valeurs de pathogene", catalogues);
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SARM" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Suspendre SARM" }));

    // Assert
    const [, sarm] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(sarm).toHaveTextContent("SuspendueModifier SARMRéactiver SARMRetirer SARM");
    expect(await catalogues.listerValeursEnVigueur(PATHOGENES.id)).toEqual([ERV]);
    expect(await violations(container)).toEqual([]);
  });

  it("explique l'effet d'une suspension avant de la confirmer, sans violation", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Valeurs de pathogene");

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SARM" }));

    // Assert
    expect(within(modale()).getByRole("heading", { name: "Suspendre la valeur SARM" })).toBeInTheDocument();
    expect(within(modale()).getByText(/Les données qui l'emploient déjà restent intactes/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("réactive une valeur suspendue (MT-04 bis, CA-5)", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Valeurs de pathogene", memoire([KPC]));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Réactiver KPC" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Réactiver KPC" }));

    // Assert
    const [, kpc] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(kpc).toHaveTextContent("En vigueurModifier KPCSuspendre KPC");
  });

  it("explique le refus d'une suspension (MT-04 bis, CA-6)", async () => {
    // Arrange
    const catalogues = memoire();
    catalogues.changerDisponibilite = () => Promise.reject(new ErreurApi(422, "referentiel.valeur.deja-suspendue"));
    const { utilisateur, container } = await ouvrir("Valeurs de pathogene", catalogues);
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Suspendre SARM" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Suspendre SARM" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Cette valeur est déjà suspendue.");
    expect(await violations(container)).toEqual([]);
  });

  it("ne propose ni suspension ni réactivation d'une valeur retirée", async () => {
    // Act
    await ouvrir("Valeurs de pathogene", memoire([EPC]));

    // Assert
    await within(modale()).findByRole("table");
    expect(within(modale()).queryByRole("button", { name: "Suspendre EPC" })).not.toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Réactiver EPC" })).not.toBeInTheDocument();
  });

  it("affiche l'état suspendu et ses actions en anglais", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { catalogues: memoire([KPC]), langue: "en-CA" });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Values of pathogene" }));

    // Assert
    const [, kpc] = within(await within(modale()).findByRole("table")).getAllByRole("row");
    expect(kpc).toHaveTextContent("SuspendedEdit KPCReactivate KPC");
  });
});
