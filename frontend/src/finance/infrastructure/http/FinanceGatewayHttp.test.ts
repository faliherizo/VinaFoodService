import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { FinanceGatewayHttp } from "./FinanceGatewayHttp";

const BASE = "/api/v1/finance";
const TRANSFERT = { id: "t/1", numero: "T-2026-0001", nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "caf",
  typeChargeId: "type", etat: "RECU", valeur: 9, chargeInterne: 7.2,
  contenu: { premierObjet: "Farine", premiereQuantite: 5, premiereUniteId: "kg", nombreLignes: 1 }, envoyeLe: "2026-12-04T14:00:00Z" };

function gateway() {
  const http = new ClientHttpFactice({
    [`${BASE}/references`]: () => ({ typesCharge: [{ id: "type", code: "TRANSFERT_DENREES", libelles: { "fr-CA": "Transfert" }, enVigueur: true }],
      unites: [], sites: [{ id: "camp", code: "CAMP", nom: "Camp", actif: true, lisible: true, emetteur: true }], seuilApprobation: 500,
      cataloguesManquants: ["catalogue.unites"] }),
    [`${BASE}/denrees?texte=far`]: () => [{ id: "farine", nom: "Farine", uniteId: "kg" }],
    [`${BASE}/mets?page=1&taille=100`]: () => ({ elements: [{ id: "saute", nom: "Sauté", uniteId: null }], page: 1, taille: 100, total: 1,
      totalPages: 1 }),
    [`${BASE}/transferts?siteId=camp&sens=RECUS&page=2&taille=10`]: () => ({ elements: [TRANSFERT], page: 2, taille: 10, total: 11,
      totalPages: 2 }),
    [`${BASE}/transferts/t%2F1`]: () => ({ transfert: TRANSFERT, lignes: [{ rang: 1, objetId: "farine", objetNom: "Farine", uniteId: "kg",
      quantite: 5, quantiteRecue: 4, coutUnitaire: 1.8, valeur: 9 }], actes: { envoi: { par: "chef", le: "2026-12-04T14:00:00Z" },
      decision: null, motifRefus: null, reception: { par: "gerant", le: "2026-12-05T08:00:00Z" }, motifEcart: "Sac percé" },
    chargeInterne: { id: "c", montant: 7.2, typeChargeId: "type", inscriteLe: "2026-12-05T08:00:00Z" }, version: 1 }),
    [`${BASE}/transferts`]: () => ({ id: "t2", numero: "T-2026-0002", etat: "A_APPROUVER" }),
    [`${BASE}/transferts/t2/approbation`]: () => undefined,
    [`${BASE}/transferts/t2/refus`]: () => undefined,
    [`${BASE}/transferts/t2/reception`]: () => undefined,
    [`${BASE}/transferts/t2/annulation`]: () => undefined,
    [`${BASE}/lots-transferables?siteId=camp&denreeId=farine`]: () => [{ lotId: "l1", numero: "F-1042", peremption: "2027-01-15",
      congeleLe: null, quantite: 10 }],
    [`${BASE}/transferts/t3`]: () => ({ transfert: { ...TRANSFERT, id: "t3", etat: "ANNULE", chargeInterne: null }, lignes: [{ rang: 1,
      objetId: "farine", objetNom: "Farine", uniteId: "kg", quantite: 5, quantiteRecue: null, coutUnitaire: 1.8, valeur: 9,
      lots: [{ lotId: "l1", numero: null, peremption: "2027-01-15", congeleLe: "2026-12-01", quantite: 5 }] }],
    actes: { envoi: { par: "chef", le: "2026-12-04T14:00:00Z" }, decision: null, motifRefus: null, reception: null, motifEcart: null,
      annulation: { par: "gerant", le: "2026-12-05T08:00:00Z" }, motifAnnulation: "Camion en panne" }, chargeInterne: null, version: 1 }),
    [`${BASE}/parametres`]: () => ({ seuilApprobation: null, version: 0 }),
    [`PUT ${BASE}/parametres`]: () => undefined,
  });
  return { http, finance: new FinanceGatewayHttp(http) };
}

describe("FinanceGatewayHttp", () => {
  it("lit les références, les denrées recherchées et les mets", async () => {
    // Arrange
    const { finance } = gateway();

    // Act
    const references = await finance.lireReferences();

    // Assert
    expect(references.seuilApprobation).toBe(500);
    expect(references.sites[0]?.emetteur).toBe(true);
    expect(references.cataloguesManquants).toEqual(["catalogue.unites"]);
    expect(await finance.rechercherDenrees("far")).toEqual([{ id: "farine", nom: "Farine", uniteId: "kg" }]);
    expect(await finance.listerMets(1)).toEqual({ elements: [{ id: "saute", nom: "Sauté", uniteId: null }], page: 1, totalPages: 1, total: 1 });
  });

  it("lit une page de transferts d'un site et le détail d'un transfert", async () => {
    // Arrange
    const { finance } = gateway();

    // Act
    const page = await finance.listerTransferts("camp", "RECUS", 2);

    // Assert
    expect(page).toEqual({ elements: [TRANSFERT], page: 2, totalPages: 2, total: 11 });
    const detail = await finance.lireTransfert("t/1");
    expect(detail.version).toBe(1);
    expect(detail.chargeInterne?.montant).toBe(7.2);
    expect(detail.actes.motifEcart).toBe("Sac percé");
    expect(detail.lignes[0]?.quantiteRecue).toBe(4);
  });

  it("envoie un transfert : champs vides à null, virgule décimale acceptée", async () => {
    // Arrange
    const { http, finance } = gateway();

    // Act
    const cree = await finance.envoyer({ nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "", typeChargeId: " type ",
      lignes: [{ objetId: "farine", quantite: "2,5" }, { objetId: "", quantite: "" }] });

    // Assert
    expect(cree).toEqual({ id: "t2", numero: "T-2026-0002", etat: "A_APPROUVER" });
    expect(http.appels.at(-1)).toEqual({ chemin: `${BASE}/transferts`, corps: { nature: "DENREES", siteEmetteurId: "camp",
      siteBeneficiaireId: null, typeChargeId: "type", lignes: [{ objetId: "farine", quantite: 2.5, lots: [] }, { objetId: null, quantite: null, lots: [] }] } });
  });

  it("approuve, refuse et reçoit sur la version lue", async () => {
    // Arrange
    const { http, finance } = gateway();

    // Act
    await finance.approuver("t2", 0);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `${BASE}/transferts/t2/approbation`, corps: undefined, version: 0 });
    await finance.refuser("t2", " Budget ", 0);
    expect(http.appels.at(-1)).toEqual({ chemin: `${BASE}/transferts/t2/refus`, corps: { motif: "Budget" }, version: 0 });
    await finance.refuser("t2", "  ", 0);
    expect(http.appels.at(-1)?.corps).toEqual({ motif: null });
    await finance.recevoir("t2", { quantitesRecues: ["4", ""], motif: "" }, 1);
    expect(http.appels.at(-1)).toEqual({ chemin: `${BASE}/transferts/t2/reception`, corps: { lignes: [{ quantiteRecue: 4 },
      { quantiteRecue: null }], motif: null }, version: 1 });
  });

  it("lit les lots d'une denrée, annule sur la version lue et relit les lots et l'annulation (VF-58)", async () => {
    // Arrange
    const { http, finance } = gateway();

    // Act
    const lots = await finance.listerLots("camp", "farine");

    // Assert
    expect(lots).toEqual([{ lotId: "l1", numero: "F-1042", peremption: "2027-01-15", congeleLe: null, quantite: 10 }]);
    await finance.annuler("t2", " Camion en panne ", 0);
    expect(http.appels.at(-1)).toEqual({ chemin: `${BASE}/transferts/t2/annulation`, corps: { motif: "Camion en panne" }, version: 0 });
    await finance.annuler("t2", " ", 0);
    expect(http.appels.at(-1)?.corps).toEqual({ motif: null });
    const detail = await finance.lireTransfert("t3");
    expect(detail.lignes[0]?.lots).toEqual([{ lotId: "l1", numero: null, peremption: "2027-01-15", congeleLe: "2026-12-01", quantite: 5 }]);
    expect(detail.actes.annulation).toEqual({ par: "gerant", le: "2026-12-05T08:00:00Z" });
    expect(detail.actes.motifAnnulation).toBe("Camion en panne");
    const ancien = await finance.lireTransfert("t/1");
    expect(ancien.lignes[0]?.lots).toEqual([]);
    expect(ancien.actes.annulation).toBeNull();
    expect(ancien.actes.motifAnnulation).toBeNull();
    await finance.envoyer({ nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "caf", typeChargeId: "type",
      lignes: [{ objetId: "farine", quantite: "5", lots: [{ lotId: "l1", quantite: "4,5" }] }] });
    expect(http.appels.at(-1)?.corps).toMatchObject({ lignes: [{ objetId: "farine", quantite: 5, lots: [{ lotId: "l1", quantite: 4.5 }] }] });
  });

  it("lit puis remplace le seuil d'approbation", async () => {
    // Arrange
    const { http, finance } = gateway();

    // Act
    const parametres = await finance.lireParametres();

    // Assert
    expect(parametres).toEqual({ seuilApprobation: null, version: 0 });
    await finance.remplacerParametres("", 0);
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BASE}/parametres`, corps: { seuilApprobation: null }, version: 0 });
    await finance.remplacerParametres("500", 1);
    expect(http.appels.at(-1)?.corps).toEqual({ seuilApprobation: 500 });
  });
});
