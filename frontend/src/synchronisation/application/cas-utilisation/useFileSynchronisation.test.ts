import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { compteLocal, constatLocal, PAQUET } from "../../../test/donneesSynchronisation";
import { fileDeTest } from "../../../test/fileSynchronisation";
import type { OperationLocale } from "../../domaine/modele/Synchronisation";
import { ERREUR_REAUTHENTIFICATION, ERREUR_RESEAU, ERREUR_STOCKAGE, useFileSynchronisation } from "./useFileSynchronisation";

const CONSTAT = { commandeId: "cmd-1", denreeId: "farine", quantiteLivree: 4, estConforme: true, motifRetourId: null,
  quantiteRetournee: null };
const COMPTE = { priseId: "prise-1", denreeId: "farine", quantite: 18, uniteId: "kg", estConfirme: false };

async function demarree(operations: readonly OperationLocale[], enLigne = false) {
  const contexte = fileDeTest({ enLigne });
  await contexte.stockage().ecrire("operations", operations);
  await contexte.stockage().ecrire("paquet", PAQUET);
  await contexte.file.demarrer();
  return contexte;
}

describe("FileSynchronisation — démarrage", () => {
  it("relit les saisies et les données conservées du tenant", async () => {
    // Arrange
    const { file, stockage } = fileDeTest({ enLigne: false });
    await stockage().ecrire("operations", [compteLocal("op-a")]);

    // Act
    await file.demarrer();

    // Assert
    expect(file.instantane()).toMatchObject({ estChargee: true, estEnLigne: false, operations: [{ id: "op-a" }], paquet: null });
  });

  it("ne s'ouvre pas sans session ouverte", async () => {
    // Arrange
    const { file, session } = fileDeTest();
    session.fermer("expiree");

    // Act
    await file.demarrer();

    // Assert
    expect(file.instantane().estChargee).toBe(false);
  });

  it("ne suit le réseau qu'une fois pour le même tenant", async () => {
    // Arrange
    const { file, reseau } = fileDeTest();
    await file.demarrer();

    // Act
    await file.demarrer();

    // Assert
    expect(reseau.abonnes()).toBe(1);
  });

  it("liste les sites synchronisables", async () => {
    // Arrange
    const { file } = fileDeTest();

    // Act
    const sites = await file.sites();

    // Assert
    expect(sites.map((site) => site.nom)).toEqual(["Camp Nord", "Chantier Sud"]);
  });

  it("refuse de conserver avant le démarrage", async () => {
    // Arrange
    const { file } = fileDeTest();

    // Act & Assert
    await expect(file.telecharger("site-nord")).rejects.toThrow(ERREUR_STOCKAGE);
  });
});

describe("FileSynchronisation — saisie hors ligne", () => {
  it("conserve les données téléchargées du site", async () => {
    // Arrange
    const { file, stockage } = fileDeTest({ enLigne: false });
    await file.demarrer();

    // Act
    await file.telecharger("site-sud");

    // Assert
    expect(await stockage().lire("paquet")).toMatchObject({ site: { id: "site-sud", nom: "Chantier Sud" } });
  });

  it("met un constat en file sur la version lue, puis le suivant sur la version qu'il produira", async () => {
    // Arrange
    const { file } = await demarree([]);
    await file.saisirConstat(CONSTAT, "BC-2026-0042 — Farine");

    // Act
    await file.saisirConstat({ ...CONSTAT, denreeId: "lait" }, "BC-2026-0042 — Lait");

    // Assert
    expect(file.instantane().operations.map((operation) => operation.charge.type === "CONSTAT_RECEPTION"
      && operation.charge.constat.versionLue)).toEqual([3, 4]);
  });

  it("date un compte de l'instant du téléchargement et le conserve en attente", async () => {
    // Arrange
    const { file, stockage } = await demarree([]);

    // Act
    await file.saisirCompte(COMPTE, "Farine tout usage");

    // Assert
    expect(await stockage().lire("operations")).toMatchObject([{ id: "op-1", statut: "EN_ATTENTE", siteId: "site-nord",
      saisieLe: "2026-12-05T12:00:00.000Z", charge: { compte: { luLe: PAQUET.validite.telechargeLe } } }]);
  });

  it("refuse une saisie sans données de site", async () => {
    // Arrange
    const { file } = fileDeTest({ enLigne: false });
    await file.demarrer();

    // Act & Assert
    await expect(file.saisirCompte(COMPTE, "Farine")).rejects.toThrow("Données du site absentes");
  });
});

describe("FileSynchronisation — rejeu", () => {
  it("envoie une saisie en ligne, la tient pour appliquée et relit les données du site", async () => {
    // Arrange
    const { file, gateway } = await demarree([], true);

    // Act
    await file.saisirCompte(COMPTE, "Farine tout usage");

    // Assert
    expect([file.instantane().operations[0]?.statut, gateway.telechargements, file.instantane().derniereSynchronisation])
      .toEqual(["APPLIQUEE", 1, "2026-12-05T12:00:00.000Z"]);
  });

  it("rejoue la file au retour du réseau", async () => {
    // Arrange
    const { file, reseau, gateway } = await demarree([compteLocal("op-a")]);

    // Act
    reseau.basculer(true);

    // Assert
    await expect.poll(() => file.instantane().operations[0]?.statut).toBe("APPLIQUEE");
    expect([file.instantane().estEnLigne, gateway.lots.length]).toEqual([true, 1]);
  });

  it("envoie par lots de 100, sans relire de données absentes", async () => {
    // Arrange
    const { file, gateway, stockage } = fileDeTest();
    await stockage().ecrire("operations", Array.from({ length: 101 }, (_, indice) => compteLocal(`op-${String(indice)}`)));

    // Act
    await file.demarrer();

    // Assert
    expect([gateway.lots.map((lot) => lot.length), gateway.telechargements]).toEqual([[100, 1], 0]);
  });

  it("n'envoie qu'un rejeu à la fois", async () => {
    // Arrange
    const { file, gateway, reseau } = await demarree([compteLocal("op-a")]);
    reseau.basculer(true);

    // Act
    await Promise.all([file.synchroniser(), file.synchroniser()]);

    // Assert
    expect(gateway.lots).toHaveLength(1);
  });

  it("tient une saisie déjà reçue par le serveur pour déjà appliquée", async () => {
    // Arrange
    const { file, gateway, reseau } = await demarree([compteLocal("op-a")]);
    gateway.appliquees.add("op-a");
    reseau.basculer(true);

    // Act
    await file.synchroniser();

    // Assert
    expect(file.instantane().operations[0]?.statut).toBe("DOUBLON");
  });

  it("laisse la file intacte tant que la session est fermée (jeton expiré)", async () => {
    // Arrange
    const { file, gateway, session, reseau } = await demarree([compteLocal("op-a")]);
    session.fermer("expiree");
    reseau.basculer(true);

    // Act
    await file.synchroniser();

    // Assert
    expect([gateway.lots.length, file.instantane().operations[0]?.statut]).toEqual([0, "EN_ATTENTE"]);
  });

  it.each([
    [new ErreurApi(401, "commun.non-authentifie"), ERREUR_REAUTHENTIFICATION],
    [new TypeError("Failed to fetch"), ERREUR_RESEAU],
    [new ErreurApi(400, "synchronisation.lot.vide"), "synchronisation.lot.vide"],
  ])("garde la saisie en attente après un échec d'envoi (%s)", async (echec, code) => {
    // Arrange
    const { file, gateway, reseau } = await demarree([compteLocal("op-a")]);
    gateway.echec = echec;
    reseau.basculer(true);

    // Act
    await file.synchroniser();

    // Assert
    expect([file.instantane().erreur, file.instantane().progression, file.instantane().operations[0]?.statut])
      .toEqual([code, null, "EN_ATTENTE"]);
  });
});

describe("FileSynchronisation — conflits et refus", () => {
  it("présente un conflit sans rien écraser", async () => {
    // Arrange
    const { file, gateway, reseau } = await demarree([constatLocal("op-a")]);
    gateway.reponses.set("op-a", { statut: "CONFLIT", code: "commun.conflit.modification-concurrente", version: null,
      conflit: { auteur: "Marc Tremblay", modifieLe: "2026-12-05T11:30:00Z" } });
    reseau.basculer(true);

    // Act
    await file.synchroniser();

    // Assert
    expect(file.instantane().operations[0]).toMatchObject({ statut: "CONFLIT", conflit: { auteur: "Marc Tremblay" } });
  });

  it("abandonne la saisie quand la personne garde la donnée du serveur", async () => {
    // Arrange
    const { file } = await demarree([constatLocal("op-a", "CONFLIT")]);

    // Act
    await file.resoudre("op-a", "serveur");

    // Assert
    expect(file.instantane().operations).toEqual([]);
  });

  it("rejoue la saisie sous une nouvelle clé, sur la version relue, quand la personne garde la sienne", async () => {
    // Arrange
    const { file, gateway, reseau } = await demarree([constatLocal("op-a", "CONFLIT", 2)]);
    reseau.basculer(true);
    await file.synchroniser();

    // Act
    await file.resoudre("op-a", "mienne");

    // Assert
    expect(gateway.lots.flat().map((operation) => [operation.id, operation.charge.type === "CONSTAT_RECEPTION"
      && operation.charge.constat.versionLue])).toEqual([["op-1", 3]]);
  });

  it("ignore la résolution d'une saisie qui n'est pas en conflit", async () => {
    // Arrange
    const { file } = await demarree([compteLocal("op-a")]);

    // Act
    await file.resoudre("op-a", "serveur");

    // Assert
    expect(file.instantane().operations).toHaveLength(1);
  });

  it("retire une saisie refusée, et elle seule", async () => {
    // Arrange
    const { file } = await demarree([constatLocal("op-a", "REFUSEE"), compteLocal("op-b")]);
    await file.retirer("op-b");

    // Act
    await file.retirer("op-a");

    // Assert
    expect(file.instantane().operations.map((operation) => operation.id)).toEqual(["op-b"]);
  });
});

describe("FileSynchronisation — fin de session", () => {
  it("efface le stockage du tenant quand rien n'attend", async () => {
    // Arrange
    const { file, stockage, reseau } = await demarree([compteLocal("op-a", "APPLIQUEE")]);

    // Act
    await file.fermer();

    // Assert
    expect([stockage().effacements, reseau.abonnes(), file.instantane().estChargee]).toEqual([1, 0, false]);
  });

  it("garde, chiffrées, les saisies en attente et les conflits", async () => {
    // Arrange
    const { file, stockage } = await demarree([compteLocal("op-a"), constatLocal("op-b", "CONFLIT")]);

    // Act
    await file.fermer();

    // Assert
    expect([stockage().effacements, (await stockage().lire<unknown[]>("operations"))?.length]).toEqual([0, 2]);
  });

  it("avise ses abonnés jusqu'à leur désabonnement", async () => {
    // Arrange
    const { file } = fileDeTest({ enLigne: false });
    const avis: string[] = [];
    const desabonner = file.abonner(() => { avis.push("changement"); });
    await file.demarrer();
    desabonner();

    // Act
    await file.fermer();

    // Assert
    expect(avis).toEqual(["changement"]);
  });
});

describe("useFileSynchronisation", () => {
  it("exige la file dans le contexte de l'application", () => {
    // Arrange
    const appel = () => renderHook(() => useFileSynchronisation());

    // Act & Assert
    expect(appel).toThrow("ContexteSynchronisation absent");
  });
});
