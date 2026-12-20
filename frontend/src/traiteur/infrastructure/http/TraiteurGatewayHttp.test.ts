import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { SaisieDemande } from "../../domaine/modele/Traiteur";
import { TraiteurGatewayHttp } from "./TraiteurGatewayHttp";

const BASE = "/api/v1/traiteur";
const MA_DEMANDE = { id: "d1", siteId: "s", nomSite: "Camp Lac-Vert", typeTraiteurId: "t", date: "2026-12-10", heure: "10:00",
  personnes: 18, lieu: "Salle B", etat: "SOUMISE", demandeeLe: "2026-12-03T14:12:00Z" };
const DETAIL = { id: "d/1", siteId: "s", typeTraiteurId: "t", date: "2026-12-10", heure: "10:00", personnes: 18, lieu: "Salle B",
  etat: "ACCEPTEE", demandeeLe: "2026-12-03T14:12:00Z" };
const SAISIE: SaisieDemande = { typeTraiteurId: "t", date: "2026-12-10", heure: "10:00", personnes: " 18 ", lieu: " Salle B ",
  restrictions: "", remarques: "Café décaféiné", courrielAvis: "", consentementAvis: false };

function gateway() {
  const http = new ClientHttpFactice({
    [`${BASE}/references`]: () => ({ typesTraiteur: [{ id: "t", code: "PAUSE_CAFE", libelles: { "fr-CA": "Pause-café" }, enVigueur: true },
      { id: "r", code: "RETIRE", enVigueur: false }], sites: [{ id: "s", nom: "Camp Lac-Vert" }], delaiMinimalHeures: 72 }),
    [`${BASE}/mes-demandes?page=2&taille=10`]: () => ({ elements: [MA_DEMANDE, { ...MA_DEMANDE, id: "d2", restrictions: "2 sans gluten",
      remarques: "Muffins", message: "Délai trop court", etat: "REFUSEE" }], page: 2, taille: 10, total: 12 }),
    [`${BASE}/demandes`]: () => ({ id: "d-nouvelle" }),
    [`PUT ${BASE}/demandes/d%2F1`]: () => undefined,
    [`${BASE}/demandes/d%2F1/annulation`]: () => undefined,
    [`DELETE ${BASE}/demandes/d%2F1/avis-courriel`]: () => undefined,
    [`${BASE}/demandes?siteId=s&etats=SOUMISE&etats=PRECISION_DEMANDEE&page=1&taille=10`]: () => ({ page: 1, taille: 10, total: 1,
      elements: [{ id: "d1", typeTraiteurId: "t", date: "2026-12-10", heure: "10:00", personnes: 18, etat: "SOUMISE",
        demandeeLe: "2026-12-03T14:12:00Z" }] }),
    [`${BASE}/demandes/d%2F1`]: () => DETAIL,
    [`${BASE}/demandes/d%2F2`]: () => ({ ...DETAIL, id: "d/2", restrictions: "2 sans gluten", remarques: "Muffins", demandeur: "Alex Morin",
      message: "Confirmé", coutEstime: { montant: 61.2, estPartiel: true }, avisCourriel: true,
      coutService: { reference: "TRAITEUR-1A2B3C4D", categorie: "ENGAGEMENT", etabliLe: "2026-12-10T15:00:00Z", valeurSorties: 9,
        forfaitParPersonne: 2.5, personnes: 18, montant: 54 },
      proposition: [{ nature: "METS", objetId: "m", nom: "Muffins", quantite: 18 }, { nature: "DENREE", objetId: "c", nom: "Café",
        quantite: 1.5, uniteId: "u-kg" }],
      historique: [{ etat: "SOUMISE", le: "2026-12-03T14:12:00Z" }, { etat: "ACCEPTEE", le: "2026-12-04T09:00:00Z", message: "Confirmé" }] }),
    [`${BASE}/demandes/d%2F1/decisions`]: () => undefined,
    [`${BASE}/demandes/d%2F1/service`]: () => undefined,
    [`${BASE}/estimations`]: () => ({ estPartiel: true }),
    [`${BASE}/mets?page=1&taille=10`]: () => ({ elements: [{ id: "m", nom: "Muffins" }], page: 1, taille: 10, total: 1 }),
    [`${BASE}/denrees?texte=caf%C3%A9`]: () => [{ id: "c", nom: "Café", unitePrincipaleId: "u-kg" }],
    [`${BASE}/parametres`]: () => ({ delaiMinimalHeures: 72, avisCourrielResident: true, version: 3 }),
    [`PUT ${BASE}/parametres`]: () => undefined,
    [`${BASE}/parametres/imputation`]: () => ({ categorie: "CONSOMMATION", forfaits: [{ typeTraiteurId: "t", montantParPersonne: 2.5 }],
      version: 4 }),
    [`PUT ${BASE}/parametres/imputation`]: () => undefined,
  });
  return { http, traiteur: new TraiteurGatewayHttp(http) };
}

describe("TraiteurGatewayHttp", () => {
  it("lit les références ; listes et libellés absents vides", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const references = await traiteur.references();

    // Assert
    expect(references).toEqual({ typesTraiteur: [{ id: "t", code: "PAUSE_CAFE", libelles: { "fr-CA": "Pause-café" }, estEnVigueur: true },
      { id: "r", code: "RETIRE", libelles: {}, estEnVigueur: false }], unites: [], sites: [{ id: "s", nom: "Camp Lac-Vert" }],
    delaiMinimalHeures: 72, avisCourrielResident: false, cataloguesManquants: [] });
  });

  it("lit une page des demandes du résident ; champs absents nuls, nombre de pages calculé", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const page = await traiteur.mesDemandes(2);

    // Assert
    expect(page.totalPages).toBe(2);
    expect(page.total).toBe(12);
    expect(page.elements[0]).toEqual({ ...MA_DEMANDE, restrictions: null, remarques: null, message: null, courrielAvis: null });
    expect(page.elements[1]).toMatchObject({ restrictions: "2 sans gluten", remarques: "Muffins", message: "Délai trop court" });
  });

  it("dépose une demande : textes nettoyés, vides envoyés nuls, nombre lu", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    const id = await traiteur.deposer({ ...SAISIE, siteId: "s" });

    // Assert
    expect(id).toBe("d-nouvelle");
    expect(http.appels[0]?.corps).toEqual({ siteId: "s", typeTraiteurId: "t", date: "2026-12-10", heure: "10:00", personnes: 18,
      lieu: "Salle B", restrictions: null, remarques: "Café décaféiné", courrielAvis: null, consentementAvis: false });
  });

  it("dépose une demande avec l'adresse d'avis nettoyée et le consentement donné", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    await traiteur.deposer({ ...SAISIE, siteId: "s", courrielAvis: " alex@exemple.test ", consentementAvis: true });

    // Assert
    expect(http.appels[0]?.corps).toMatchObject({ courrielAvis: "alex@exemple.test", consentementAvis: true });
  });

  it("retire l'adresse d'avis d'une demande par sa ressource propre", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    await traiteur.retirerAvis("d/1");

    // Assert
    expect(http.appels).toEqual([{ chemin: `DELETE ${BASE}/demandes/d%2F1/avis-courriel`, corps: undefined }]);
  });

  it("modifie une demande sans site, puis l'annule", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    await traiteur.modifier("d/1", { ...SAISIE, personnes: "" });

    // Assert
    expect(http.appels[0]).toEqual({ chemin: `PUT ${BASE}/demandes/d%2F1`, corps: { typeTraiteurId: "t", date: "2026-12-10",
      heure: "10:00", personnes: null, lieu: "Salle B", restrictions: null, remarques: "Café décaféiné", courrielAvis: null,
      consentementAvis: false } });
    await traiteur.annuler("d/1");
    expect(http.appels[1]?.chemin).toBe(`${BASE}/demandes/d%2F1/annulation`);
  });

  it("lit les demandes d'un site dans plusieurs états", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const page = await traiteur.demandes("s", ["SOUMISE", "PRECISION_DEMANDEE"], 1);

    // Assert
    expect(page.elements).toEqual([{ id: "d1", typeTraiteurId: "t", date: "2026-12-10", heure: "10:00", personnes: 18, demandeur: null,
      etat: "SOUMISE", demandeeLe: "2026-12-03T14:12:00Z", avisCourriel: false }]);
  });

  it("lit le détail minimal d'une demande", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const detail = await traiteur.demande("d/1");

    // Assert
    expect(detail).toEqual({ ...DETAIL, restrictions: null, remarques: null, demandeur: null, message: null, proposition: [],
      coutEstime: null, historique: [], avisCourriel: false, coutService: null });
  });

  it("lit le détail complet : proposition, coût figé, historique", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const detail = await traiteur.demande("d/2");

    // Assert
    expect(detail.proposition).toEqual([{ nature: "METS", objetId: "m", nom: "Muffins", quantite: 18, uniteId: null },
      { nature: "DENREE", objetId: "c", nom: "Café", quantite: 1.5, uniteId: "u-kg" }]);
    expect(detail.coutEstime).toEqual({ montant: 61.2, estPartiel: true });
    expect(detail.historique).toEqual([{ etat: "SOUMISE", le: "2026-12-03T14:12:00Z", message: null },
      { etat: "ACCEPTEE", le: "2026-12-04T09:00:00Z", message: "Confirmé" }]);
    expect(detail).toMatchObject({ restrictions: "2 sans gluten", remarques: "Muffins", demandeur: "Alex Morin", message: "Confirmé",
      avisCourriel: true });
    expect(detail.coutService).toEqual({ reference: "TRAITEUR-1A2B3C4D", categorie: "ENGAGEMENT", etabliLe: "2026-12-10T15:00:00Z",
      valeurSorties: 9, forfaitParPersonne: 2.5, personnes: 18, montant: 54 });
  });

  it("lit un coût de service aux montants masqués", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${BASE}/demandes/d`]: () => ({ ...DETAIL, id: "d", coutService: { reference: "TRAITEUR-1",
      categorie: "AUCUNE", etabliLe: "2026-12-10T15:00:00Z" } }) });
    const traiteur = new TraiteurGatewayHttp(http);

    // Act
    const detail = await traiteur.demande("d");

    // Assert
    expect(detail.coutService).toEqual({ reference: "TRAITEUR-1", categorie: "AUCUNE", etabliLe: "2026-12-10T15:00:00Z",
      valeurSorties: null, forfaitParPersonne: null, personnes: null, montant: null });
  });

  it("lit l'imputation et la remplace sur la version lue : chaque type à son rang, un forfait vide vaut 0", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    const imputation = await traiteur.lireImputation();

    // Assert
    expect(imputation).toEqual({ categorie: "CONSOMMATION", forfaits: [{ typeTraiteurId: "t", montantParPersonne: 2.5 }], version: 4 });
    await traiteur.remplacerImputation({ categorie: "ENGAGEMENT", forfaits: [{ typeTraiteurId: "t", montantParPersonne: "12,5" },
      { typeTraiteurId: "u", montantParPersonne: " " }, { typeTraiteurId: "v", montantParPersonne: "abc" }] }, 4);
    expect(http.appels[1]).toEqual({ chemin: `PUT ${BASE}/parametres/imputation`, version: 4, corps: { categorie: "ENGAGEMENT",
      forfaits: [{ typeTraiteurId: "t", montantParPersonne: 12.5 }, { typeTraiteurId: "u", montantParPersonne: 0 },
        { typeTraiteurId: "v", montantParPersonne: Number.NaN }] } });
  });

  it("lit une imputation sans forfait", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${BASE}/parametres/imputation`]: () => ({ categorie: "AUCUNE", version: 0 }) });
    const traiteur = new TraiteurGatewayHttp(http);

    // Act
    const imputation = await traiteur.lireImputation();

    // Assert
    expect(imputation).toEqual({ categorie: "AUCUNE", forfaits: [], version: 0 });
  });

  it("envoie une acceptation avec sa proposition, un refus avec son message seulement", async () => {
    // Arrange
    const { http, traiteur } = gateway();
    const proposition = [{ nature: "METS" as const, objetId: "m", nom: "Muffins", quantite: "18", uniteId: null },
      { nature: "DENREE" as const, objetId: "c", nom: "Café", quantite: "1,5", uniteId: "u-kg" }];

    // Act
    await traiteur.decider({ demandeId: "d/1", decision: "ACCEPTER", message: " ", proposition });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ decision: "ACCEPTER", message: null, proposition: [
      { nature: "METS", objetId: "m", quantite: 18 }, { nature: "DENREE", objetId: "c", quantite: 1.5 }] });
    await traiteur.decider({ demandeId: "d/1", decision: "REFUSER", message: " Délai trop court ", proposition });
    expect(http.appels[1]?.corps).toEqual({ decision: "REFUSER", message: "Délai trop court" });
  });

  it("marque une demande servie et chiffre une proposition", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    await traiteur.servir("d/1");

    // Assert
    expect(http.appels[0]?.chemin).toBe(`${BASE}/demandes/d%2F1/service`);
    const cout = await traiteur.estimer({ siteId: "s", date: "2026-12-10", proposition: [{ nature: "METS", objetId: "m", nom: "Muffins",
      quantite: "18", uniteId: null }] });
    expect(cout).toEqual({ montant: null, estPartiel: true });
    expect(http.appels[1]?.corps).toEqual({ siteId: "s", date: "2026-12-10", proposition: [{ nature: "METS", objetId: "m", quantite: 18 }] });
  });

  it("lit les mets et cherche les denrées", async () => {
    // Arrange
    const { traiteur } = gateway();

    // Act
    const mets = await traiteur.mets(1);

    // Assert
    expect(mets).toEqual({ elements: [{ id: "m", nom: "Muffins" }], page: 1, totalPages: 1, total: 1 });
    expect(await traiteur.denrees("café")).toEqual([{ id: "c", nom: "Café", unitePrincipaleId: "u-kg" }]);
  });

  it("lit et remplace les paramètres sur la version lue", async () => {
    // Arrange
    const { http, traiteur } = gateway();

    // Act
    const parametres = await traiteur.lireParametres();

    // Assert
    expect(parametres).toEqual({ delaiMinimalHeures: 72, avisCourrielResident: true, version: 3 });
    await traiteur.remplacerParametres({ delaiMinimalHeures: "48", avisCourrielResident: false }, 3);
    expect(http.appels[1]).toEqual({ chemin: `PUT ${BASE}/parametres`, corps: { delaiMinimalHeures: 48, avisCourrielResident: false },
      version: 3 });
  });

  it("tolère des listes absentes : références et page vides", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${BASE}/references`]: () => ({ delaiMinimalHeures: 24 }),
      [`${BASE}/mets?page=1&taille=10`]: () => ({ page: 1, taille: 10, total: 0 }) });
    const traiteur = new TraiteurGatewayHttp(http);

    // Act
    const references = await traiteur.references();

    // Assert
    expect(references).toEqual({ typesTraiteur: [], unites: [], sites: [], delaiMinimalHeures: 24, avisCourrielResident: false,
      cataloguesManquants: [] });
    expect(await traiteur.mets(1)).toEqual({ elements: [], page: 1, totalPages: 1, total: 0 });
  });
});
