import { describe, expect, it } from "vitest";
import { compteLocal, constatLocal, PAQUET } from "../../../test/donneesSynchronisation";
import type { EtatSynchronisation, ReceptionPaquet } from "../modele/Synchronisation";
import {
  appliquerResultats, bandeau, choisi, enAttente, enConflit, estExpire, formaterInstant, premierArticle, resoudre, saisiesRecentes, valeurLocale,
  valeurServeur, versionAttendue,
} from "./synchronisation";

const MAINTENANT = new Date("2026-12-05T12:00:00Z");
const ETAT: EtatSynchronisation = { estEnLigne: true, estChargee: true, operations: [], paquet: PAQUET, progression: null,
  derniereSynchronisation: null, erreur: null };

describe("estExpire", () => {
  it.each([
    [null, false],
    [PAQUET, false],
    [{ ...PAQUET, validite: { ...PAQUET.validite, valideJusquau: "2026-12-05T12:00:00Z" } }, true],
  ])("tient les données pour expirées à leur échéance (%#)", (paquet, attendu) => {
    // Arrange
    const instant = MAINTENANT;

    // Act
    const expire = estExpire(paquet, instant);

    // Assert
    expect(expire).toBe(attendu);
  });
});

describe("bandeau", () => {
  it.each([
    [{ ...ETAT, paquet: { ...PAQUET, validite: { ...PAQUET.validite, valideJusquau: "2026-12-01T00:00:00Z" } } }, "expire"],
    [{ ...ETAT, progression: { faites: 0, total: 3 } }, "synchronisation"],
    [{ ...ETAT, operations: [constatLocal("a", "CONFLIT")] }, "conflit"],
    [ETAT, "en-ligne"],
    [{ ...ETAT, estEnLigne: false }, "hors-ligne"],
  ])("donne la priorité à l'expiration, puis à la synchronisation, au conflit et au réseau (%#)", (etat, genre) => {
    // Arrange
    const instant = MAINTENANT;

    // Act
    const resultat = bandeau(etat, instant);

    // Assert
    expect(resultat.genre).toBe(genre);
  });

  it("compte les saisies en attente et les conflits", () => {
    // Arrange
    const etat = { ...ETAT, operations: [compteLocal("a"), compteLocal("b"), constatLocal("c", "CONFLIT"), compteLocal("d", "APPLIQUEE")] };

    // Act
    const resultat = bandeau(etat, MAINTENANT);

    // Assert
    expect(resultat).toEqual({ genre: "conflit", enAttente: 2, conflits: 1, faites: 0, total: 0 });
  });
});

describe("bandeau en cours de synchronisation", () => {
  it("porte la progression", () => {
    // Arrange
    const etat = { ...ETAT, progression: { faites: 2, total: 5 } };

    // Act
    const resultat = bandeau(etat, MAINTENANT);

    // Assert
    expect(resultat).toMatchObject({ genre: "synchronisation", faites: 2, total: 5 });
  });
});

describe("choix dans une liste", () => {
  it("rend l'élément choisi", () => {
    // Arrange
    const receptions = PAQUET.receptions;

    // Act
    const reception = choisi(receptions, (candidate) => candidate.commandeId === "cmd-1");

    // Assert
    expect(reception.numero).toBe("BC-2026-0042");
  });

  it("refuse un choix absent de la liste", () => {
    // Arrange
    const receptions = PAQUET.receptions;

    // Act & Assert
    expect(() => choisi(receptions, (candidate) => candidate.commandeId === "cmd-x")).toThrow("Choix absent");
  });

  it.each([[PAQUET.receptions[0], "farine"], [{ ...PAQUET.receptions[0], articles: [] }, ""]])(
    "propose le premier article attendu, ou aucun (%#)", (reception, attendu) => {
      // Arrange
      const source = reception as ReceptionPaquet;

      // Act
      const denreeId = premierArticle(source);

      // Assert
      expect(denreeId).toBe(attendu);
    });
});

describe("filtres de la file", () => {
  it("sépare les saisies en attente de celles en conflit", () => {
    // Arrange
    const operations = [compteLocal("a"), constatLocal("b", "CONFLIT"), compteLocal("c", "REFUSEE")];

    // Act
    const ids = [enAttente(operations).map((o) => o.id), enConflit(operations).map((o) => o.id)];

    // Assert
    expect(ids).toEqual([["a"], ["b"]]);
  });

  it("présente les saisies les plus récentes d'abord", () => {
    // Arrange
    const operations = [compteLocal("a"), constatLocal("b")];

    // Act
    const triees = saisiesRecentes(operations);

    // Assert
    expect(triees.map((o) => o.id)).toEqual(["b", "a"]);
  });
});

describe("versionAttendue", () => {
  it("ajoute à la version lue un par constat en attente de la même réception", () => {
    // Arrange
    const autreReception = { ...constatLocal("d"), charge: { type: "CONSTAT_RECEPTION" as const, constat: { commandeId: "cmd-2",
      denreeId: "x", versionLue: 0, quantiteLivree: 1, estConforme: true, motifRetourId: null, quantiteRetournee: null } } };
    const operations = [constatLocal("a"), constatLocal("b", "APPLIQUEE"), compteLocal("c"), autreReception];

    // Act
    const version = versionAttendue(PAQUET, operations, "cmd-1");

    // Assert
    expect(version).toBe(4);
  });

  it("part de zéro pour une réception absente des données", () => {
    // Arrange
    const operations = [constatLocal("a")];

    // Act
    const version = versionAttendue(PAQUET, operations, "cmd-inconnue");

    // Assert
    expect(version).toBe(0);
  });
});

describe("appliquerResultats", () => {
  it("applique le résultat de chaque saisie envoyée et laisse les autres en attente", () => {
    // Arrange
    const operations = [compteLocal("a"), compteLocal("b")];
    const conflit = { auteur: null, modifieLe: "2026-12-05T11:00:00Z" };

    // Act
    const resultat = appliquerResultats(operations, [{ operationId: "a", statut: "CONFLIT", code: "c", version: null, conflit }]);

    // Assert
    expect(resultat.map((o) => [o.statut, o.code, o.conflit])).toEqual([["CONFLIT", "c", conflit], ["EN_ATTENTE", null, null]]);
  });
});

describe("resoudre", () => {
  const contexte = { cle: "op-neuve", paquet: PAQUET, operations: [constatLocal("autre")], maintenant: MAINTENANT };

  it("abandonne la saisie quand la personne garde la donnée du serveur", () => {
    // Arrange
    const operation = constatLocal("a", "CONFLIT");

    // Act
    const resolue = resoudre(operation, "serveur", contexte);

    // Assert
    expect(resolue).toBeNull();
  });

  it("rejoue un constat sous une nouvelle clé, après les constats en attente de la réception", () => {
    // Arrange
    const operation = constatLocal("a", "CONFLIT", 1);

    // Act
    const resolue = resoudre(operation, "mienne", contexte);

    // Assert
    expect(resolue).toMatchObject({ id: "op-neuve", statut: "EN_ATTENTE", code: null, conflit: null,
      saisieLe: "2026-12-05T12:00:00.000Z", charge: { constat: { versionLue: 4 } } });
  });

  it("rejoue un compte en le datant de la relecture", () => {
    // Arrange
    const operation = compteLocal("a", "CONFLIT");

    // Act
    const resolue = resoudre(operation, "mienne", contexte);

    // Assert
    expect(resolue?.charge).toMatchObject({ type: "COMPTE_INVENTAIRE", compte: { luLe: "2026-12-05T12:00:00.000Z", quantite: 18 } });
  });
});

describe("valeurs comparées d'un conflit", () => {
  it.each([[compteLocal("a"), 18], [constatLocal("b"), 4]])("lit la valeur saisie (%#)", (operation, attendu) => {
    // Arrange
    const saisie = operation;

    // Act
    const valeur = valeurLocale(saisie);

    // Assert
    expect(valeur).toBe(attendu);
  });

  it.each([
    [compteLocal("a"), PAQUET, null],
    [{ ...compteLocal("a"), charge: { type: "COMPTE_INVENTAIRE" as const, compte: { priseId: "prise-1", denreeId: "lait",
      quantite: 1, uniteId: "l", estConfirme: false, luLe: "" } } }, PAQUET, 12],
    [compteLocal("a"), { ...PAQUET, prise: null }, null],
    [compteLocal("a"), null, null],
    [constatLocal("b"), PAQUET, null],
    [{ ...constatLocal("b"), charge: { type: "CONSTAT_RECEPTION" as const, constat: { commandeId: "cmd-1", denreeId: "lait",
      versionLue: 3, quantiteLivree: 5, estConforme: true, motifRetourId: null, quantiteRetournee: null } } }, PAQUET, 6],
    [{ ...constatLocal("b"), charge: { type: "CONSTAT_RECEPTION" as const, constat: { commandeId: "cmd-9", denreeId: "lait",
      versionLue: 3, quantiteLivree: 5, estConforme: true, motifRetourId: null, quantiteRetournee: null } } }, PAQUET, null],
    [constatLocal("b"), null, null],
  ])("relit la valeur du serveur dans les données du site (%#)", (operation, paquet, attendu) => {
    // Arrange
    const donnees = paquet;

    // Act
    const valeur = valeurServeur(operation, donnees);

    // Assert
    expect(valeur).toBe(attendu);
  });

  it("écrit un instant selon la langue", () => {
    // Arrange
    const iso = "2026-12-05T17:30:00Z";

    // Act
    const texte = formaterInstant(iso, "fr-CA");

    // Assert
    expect(texte).toMatch(/2026/);
  });
});
