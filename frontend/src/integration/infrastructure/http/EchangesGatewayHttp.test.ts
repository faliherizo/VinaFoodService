import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { EchangesGatewayHttp } from "./EchangesGatewayHttp";

const R = "/api/v1/integration";
const CONNECTEUR_DTO = { fournisseur: "f/1", fournisseurCode: "DIST", fournisseurNom: "Distribution fictive", version: 1,
  reglage: { protocole: "demonstration", capacites: ["PRIX"], frequenceHeures: 0, actif: true },
  sante: { echecsConsecutifs: 0, quarantaine: 0 } };
const AVIS_DTO = { id: "a/1", numero: "ASN-1", fournisseur: "f/1", commande: { id: "c", numero: "C-2026-0042", site: "s" },
  recuLe: "2026-12-05T08:00:00Z", lignes: 2 };

function page<T>(elements: readonly T[]) {
  return { elements, page: 1, taille: 10, total: elements.length, totalPages: 1 };
}

function gateway() {
  const http = new ClientHttpFactice({
    [`${R}/protocoles`]: () => ["demonstration", "rest-json"],
    [`${R}/fournisseurs-connectables`]: () => [{ id: "f/1", code: "DIST", nom: "Distribution fictive" }],
    [`${R}/hotes-autorises`]: () => ({ hotes: ["api.fictif.example"], version: 1 }),
    [`PUT ${R}/hotes-autorises`]: () => ({ hotes: [], version: 2 }),
    [`${R}/connecteurs?page=1&taille=10`]: () => page([CONNECTEUR_DTO]),
    [`PUT ${R}/fournisseurs/f%2F1/connecteur`]: () => CONNECTEUR_DTO,
    [`${R}/fournisseurs/f%2F1/connecteur/tirage`]: () => ({ type: "PRIX", resultat: "SUCCES",
      liste: { liste: "l", etat: "APPLIQUEE", lignes: 2, enQuarantaine: 1, enErreur: 0 } }),
    [`${R}/fournisseurs/f%2F1/connecteur/test`]: () => ({ type: "TEST", resultat: "ECHEC", code: "integration.echanges.reseau" }),
    [`${R}/echanges?fournisseur=f%2F1&page=1&taille=10`]: () => page([{ id: "e", fournisseur: "f/1", type: "PRIX", resultat: "SUCCES",
      le: "2026-12-05T13:00:00Z", dureeMillisecondes: 10, volume: 2, quarantaine: 1 }]),
    [`${R}/envois-bons?etat=ABANDONNE&page=2&taille=10`]: () => page([{ id: "v", fournisseur: "f/1", commande: "c",
      numeroCommande: "C-2026-0042", suivi: { etat: "ABANDONNE", essais: 6, programmeLe: "2026-12-05T13:00:00Z" } }]),
    [`${R}/envois-bons/v%2F1/relance`]: () => "",
    [`${R}/avis-livraison?commande=C-2026-0042&page=1&taille=10`]: () => page([AVIS_DTO]),
    [`${R}/avis-livraison/a%2F1`]: () => ({ avis: AVIS_DTO, conforme: false, ecarts: [
      { type: "QUANTITE", commandee: { codeProduit: "DN-1", denree: "Riz", format: "Sac", quantite: 3 }, annoncee: { codeProduit: "DN-1",
        quantite: 2 }, difference: -1 },
      { type: "MANQUANT", commandee: { codeProduit: "DN-2", denree: "Orge", format: "Sac", quantite: 1 } },
      { type: "NON_COMMANDE", annoncee: { codeProduit: "DN-9", quantite: 1 } }] }),
  });
  return { http, echanges: new EchangesGatewayHttp(http) };
}

describe("EchangesGatewayHttp", () => {
  it("lit les stratégies, les fournisseurs connectables et les hôtes autorisés", async () => {
    // Arrange
    const { echanges } = gateway();

    // Act
    const lus = await Promise.all([echanges.listerProtocoles(), echanges.listerFournisseurs(), echanges.lireHotes()]);

    // Assert
    expect(lus).toEqual([["demonstration", "rest-json"], [{ id: "f/1", code: "DIST", nom: "Distribution fictive" }],
      { hotes: ["api.fictif.example"], version: 1 }]);
  });

  it("remplace les hôtes sur la version lue", async () => {
    // Arrange
    const { echanges, http } = gateway();

    // Act
    await echanges.definirHotes([], 1);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${R}/hotes-autorises`, corps: { hotes: [] }, version: 1 }]);
  });

  it("lit les connecteurs paginés, absences comprises", async () => {
    // Arrange
    const { echanges } = gateway();

    // Act
    const connecteurs = await echanges.listerConnecteurs(1);

    // Assert
    expect(connecteurs.elements[0]).toEqual({ fournisseur: "f/1", fournisseurCode: "DIST", fournisseurNom: "Distribution fictive",
      version: 1, reglage: { protocole: "demonstration", adresse: null, secret: null, capacites: ["PRIX"], frequenceHeures: 0, actif: true },
      sante: { dernierSucces: null, dernierEchec: null, dernierCode: null, echecsConsecutifs: 0, ouvertJusqua: null, prochainTirage: null,
        quarantaine: 0 } });
  });

  it("règle un connecteur sur la version lue, avec le seul nom du secret", async () => {
    // Arrange
    const { echanges, http } = gateway();
    const reglage = { protocole: "rest-json", adresse: "https://api.fictif.example/v1", secret: "frn", capacites: ["BONS"] as const,
      frequenceHeures: 0, actif: true };

    // Act
    await echanges.reglerConnecteur("f/1", reglage, 0);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${R}/fournisseurs/f%2F1/connecteur`, corps: reglage, version: 0 }]);
  });

  it("rend le résultat d'un tirage avec ses compteurs, et celui d'un essai avec son code", async () => {
    // Arrange
    const { echanges } = gateway();

    // Act
    const resultats = await Promise.all([echanges.tirerPrix("f/1"), echanges.tester("f/1")]);

    // Assert
    expect(resultats).toEqual([{ type: "PRIX", resultat: "SUCCES", code: null, lignes: 2, enQuarantaine: 1 },
      { type: "TEST", resultat: "ECHEC", code: "integration.echanges.reseau", lignes: null, enQuarantaine: null }]);
  });

  it("lit le journal d'un fournisseur", async () => {
    // Arrange
    const { echanges } = gateway();

    // Act
    const journal = await echanges.listerEchanges("f/1", 1);

    // Assert
    expect(journal.elements[0]).toMatchObject({ type: "PRIX", code: null, reference: null });
  });

  it("lit les envois d'un état et relance un envoi", async () => {
    // Arrange
    const { echanges, http } = gateway();

    // Act
    const envois = await echanges.listerEnvois("ABANDONNE", 2);

    // Assert
    await echanges.relancerEnvoi("v/1");
    expect(envois.elements[0]).toEqual({ id: "v", fournisseur: "f/1", numeroCommande: "C-2026-0042", etat: "ABANDONNE", essais: 6,
      prochainEssai: null, dernierCode: null, envoyeLe: null });
    expect(http.appels.at(-1)?.chemin).toBe(`${R}/envois-bons/v%2F1/relance`);
  });

  it("lit les avis d'une commande et le détail de leurs écarts", async () => {
    // Arrange
    const { echanges } = gateway();

    // Act
    const [avis, detail] = await Promise.all([echanges.listerAvis("C-2026-0042", 1), echanges.lireAvis("a/1")]);

    // Assert
    expect(avis.elements[0]?.numeroCommande).toBe("C-2026-0042");
    expect(detail.livraisonPrevue).toBeNull();
    expect(detail.ecarts).toEqual([
      { type: "QUANTITE", commandee: { code: "DN-1", denree: "Riz", quantite: 3 }, annoncee: { code: "DN-1", quantite: 2 }, difference: -1 },
      { type: "MANQUANT", commandee: { code: "DN-2", denree: "Orge", quantite: 1 }, annoncee: null, difference: null },
      { type: "NON_COMMANDE", commandee: null, annoncee: { code: "DN-9", quantite: 1 }, difference: null }]);
  });
});
