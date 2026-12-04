import { describe, expect, it } from "vitest";
import { TOUTES_LES_LISTES } from "../../domaine/modele/Tarification";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { TarificationGatewayHttp } from "./TarificationGatewayHttp";

const BASE = "/api/v1/tarification";
const LISTE_DTO = { id: "l/2", fournisseurId: "f", enVigueurLe: "2026-11-30", source: "FICHIER", etat: "EN_EXAMEN", nombreLignes: 3,
  enQuarantaine: 1, enErreur: 0, chargeeLe: "2026-11-28T14:00:00Z" };
const LIGNE_DTO = { numero: 2, codeProduit: "DN-44120", prixSaisi: "113,90", statut: "EN_QUARANTAINE" };
const CONTRAT_DTO = { id: "c/1", fournisseurId: "f", numero: "CA-2026-014", debut: "2026-01-01", fin: "2027-12-31",
  nombrePrixConvenus: 1, etat: "EN_VIGUEUR" };
const PRIX = { articleId: "a", codeProduit: "DN-44120", designation: "Bœuf", format: "10 kg", prix: 88, tolerance: 2 };

function page<T>(elements: readonly T[]) {
  return { elements, page: 1, taille: 10, total: elements.length, totalPages: 1 };
}

function gateway() {
  const http = new ClientHttpFactice({
    [`${BASE}/references`]: () => ({ fournisseurs: [{ id: "f", code: "DN", nom: "Distribution Nord" }], sites: null, perimetre: "TENANT" }),
    [`${BASE}/parametres`]: () => ({ seuilVariation: 25, version: 4 }),
    [`PUT ${BASE}/parametres`]: () => undefined,
    [`${BASE}/quarantaine`]: () => ({ lignesEnQuarantaine: 1, listesEnExamen: 1, listesRejetees: 0 }),
    [`DEPOT ${BASE}/listes-prix?fournisseurId=f&enVigueurLe=2026-11-30`]: () => ({ id: "l/3", etat: "REJETEE", nombreLignes: 2,
      enQuarantaine: 0, enErreur: 1 }),
    [`${BASE}/listes-prix?page=1&taille=10`]: () => page([{ ...LISTE_DTO, finVigueur: "2026-12-30" }]),
    [`${BASE}/listes-prix?fournisseurId=f&quarantaine=true&page=2&taille=10`]: () => page([LISTE_DTO]),
    [`${BASE}/listes-prix/l%2F2`]: () => ({ ...LISTE_DTO, version: 7 }),
    [`${BASE}/listes-prix/l%2F9`]: () => LISTE_DTO,
    [`${BASE}/listes-prix/l%2F2/lignes?page=1&taille=10`]: () => page([LIGNE_DTO]),
    [`${BASE}/listes-prix/l%2F2/lignes?statut=EN_ERREUR&page=1&taille=10`]: () => page([{ ...LIGNE_DTO, statut: "EN_ERREUR",
      designation: "Bœuf", format: "10 kg", ancienPrix: 89.5, prix: 113.9, variation: 27.3, motif: "Erreur",
      erreurs: [{ colonne: "prix", code: "tarification.ligne.prix-invalide" }, { code: "tarification.ligne.article-inconnu" }] }]),
    [`${BASE}/listes-prix/l%2F2/lignes/2/acceptation`]: () => undefined,
    [`${BASE}/listes-prix/l%2F2/lignes/2/rejet`]: () => undefined,
    [`${BASE}/contrats?page=1&taille=10`]: () => page([CONTRAT_DTO]),
    [`${BASE}/contrats?fournisseurId=f&page=1&taille=10`]: () => page([{ ...CONTRAT_DTO, siteIds: ["s"] }]),
    [`${BASE}/contrats`]: () => ({ id: "c/2" }),
    [`${BASE}/contrats/c%2F1`]: () => ({ ...CONTRAT_DTO, siteIds: ["s"], version: 3, prixConvenus: [PRIX] }),
    [`${BASE}/contrats/c%2F9`]: () => CONTRAT_DTO,
    [`${BASE}/contrats/c%2F1/prix-convenus`]: () => ({ id: "p/1" }),
  });
  return { http, tarification: new TarificationGatewayHttp(http) };
}

describe("TarificationGatewayHttp — paramètres et références", () => {
  it("lit les références ; une liste absente devient vide", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const references = await tarification.lireReferences();

    // Assert
    expect(references).toEqual({ fournisseurs: [{ id: "f", code: "DN", nom: "Distribution Nord" }], sites: [], perimetre: "TENANT" });
  });

  it("lit le seuil et sa version", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const parametres = await tarification.lireParametres();

    // Assert
    expect(parametres).toEqual({ seuilVariation: 25, version: 4 });
  });

  it("remplace le seuil saisi avec la version lue (If-Match)", async () => {
    // Arrange
    const { http, tarification } = gateway();

    // Act
    await tarification.remplacerParametres("12,5", 4);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${BASE}/parametres`, corps: { seuilVariation: 12.5 }, version: 4 }]);
  });

  it("lit le résumé de la quarantaine", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resume = await tarification.lireResumeQuarantaine();

    // Assert
    expect(resume).toEqual({ lignesEnQuarantaine: 1, listesEnExamen: 1, listesRejetees: 0 });
  });
});

describe("TarificationGatewayHttp — listes de prix", () => {
  it("dépose le fichier CSV brut, fournisseur et date en paramètres", async () => {
    // Arrange
    const { http, tarification } = gateway();
    const fichier = new Blob(["code_produit;prix\nDN-44120;113,90\n"], { type: "text/csv" });

    // Act
    const resultat = await tarification.chargerListe({ fournisseurId: "f", enVigueurLe: "2026-11-30", fichier });

    // Assert
    expect(resultat).toEqual({ id: "l/3", etat: "REJETEE", nombreLignes: 2, enQuarantaine: 0, enErreur: 1 });
    expect(http.appels[0]?.corps).toEqual({ typeMedia: "text/csv", texte: "code_produit;prix\nDN-44120;113,90\n" });
  });

  it("liste toutes les listes sans filtre ; la fin de vigueur est conservée", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerListes(TOUTES_LES_LISTES, 1);

    // Assert
    expect(resultat).toEqual({ elements: [{ ...LISTE_DTO, finVigueur: "2026-12-30" }], page: 1, totalPages: 1, total: 1 });
  });

  it("filtre les listes en quarantaine d'un fournisseur ; sans fin de vigueur, elle est nulle", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerListes({ fournisseurId: "f", quarantaine: true }, 2);

    // Assert
    expect(resultat.elements).toEqual([{ ...LISTE_DTO, finVigueur: null }]);
  });

  it("lit une liste avec sa version ; une version absente vaut 0", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const [lue, sansVersion] = [await tarification.lireListe("l/2"), await tarification.lireListe("l/9")];

    // Assert
    expect(lue.version).toBe(7);
    expect(sansVersion).toEqual({ ...LISTE_DTO, finVigueur: null, version: 0 });
  });

  it("liste les lignes ; les champs absents deviennent nuls", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerLignes("l/2", "", 1);

    // Assert
    expect(resultat.elements).toEqual([{ ...LIGNE_DTO, designation: null, format: null, ancienPrix: null, prix: null, variation: null,
      erreurs: [], motif: null }]);
  });

  it("filtre les lignes par statut ; chaque erreur garde sa colonne, ou nulle", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerLignes("l/2", "EN_ERREUR", 1);

    // Assert
    expect(resultat.elements[0]).toEqual({ ...LIGNE_DTO, statut: "EN_ERREUR", designation: "Bœuf", format: "10 kg", ancienPrix: 89.5,
      prix: 113.9, variation: 27.3, motif: "Erreur", erreurs: [{ colonne: "prix", code: "tarification.ligne.prix-invalide" },
        { colonne: null, code: "tarification.ligne.article-inconnu" }] });
  });

  it("accepte une ligne avec la version de la liste", async () => {
    // Arrange
    const { http, tarification } = gateway();

    // Act
    await tarification.accepterLigne("l/2", 2, 7);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${BASE}/listes-prix/l%2F2/lignes/2/acceptation`, corps: undefined, version: 7 }]);
  });

  it("rejette une ligne avec son motif et la version de la liste", async () => {
    // Arrange
    const { http, tarification } = gateway();

    // Act
    await tarification.rejeterLigne("l/2", 2, "Prix non négocié", 7);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${BASE}/listes-prix/l%2F2/lignes/2/rejet`, corps: { motif: "Prix non négocié" }, version: 7 }]);
  });
});

describe("TarificationGatewayHttp — contrats", () => {
  it("liste les contrats ; des sites absents deviennent une liste vide", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerContrats("", 1);

    // Assert
    expect(resultat.elements).toEqual([{ ...CONTRAT_DTO, siteIds: [] }]);
  });

  it("filtre les contrats d'un fournisseur", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const resultat = await tarification.listerContrats("f", 1);

    // Assert
    expect(resultat.elements[0]?.siteIds).toEqual(["s"]);
  });

  it("crée un contrat et rend son identifiant", async () => {
    // Arrange
    const { http, tarification } = gateway();

    // Act
    const id = await tarification.creerContrat({ fournisseurId: "f", numero: "CA-1", debut: "2026-01-01", fin: "", siteIds: ["s"] });

    // Assert
    expect(id).toBe("c/2");
    expect(http.appels[0]?.corps).toEqual({ fournisseurId: "f", numero: "CA-1", debut: "2026-01-01", fin: null, siteIds: ["s"] });
  });

  it("lit un contrat avec ses prix convenus et sa version ; absents, ils valent vide et 0", async () => {
    // Arrange
    const { tarification } = gateway();

    // Act
    const [lu, minimal] = [await tarification.lireContrat("c/1"), await tarification.lireContrat("c/9")];

    // Assert
    expect(lu).toEqual({ ...CONTRAT_DTO, siteIds: ["s"], version: 3, prixConvenus: [PRIX] });
    expect(minimal).toEqual({ ...CONTRAT_DTO, siteIds: [], version: 0, prixConvenus: [] });
  });

  it("ajoute un prix convenu avec la version du contrat", async () => {
    // Arrange
    const { http, tarification } = gateway();

    // Act
    const id = await tarification.ajouterPrixConvenu("c/1", { codeProduit: "DN-20410", prix: "21,40", tolerance: "1" }, 3);

    // Assert
    expect(id).toBe("p/1");
    expect(http.appels).toEqual([{ chemin: `${BASE}/contrats/c%2F1/prix-convenus`,
      corps: { codeProduit: "DN-20410", prix: 21.4, tolerance: 1 }, version: 3 }]);
  });
});
