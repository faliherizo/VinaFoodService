import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { BudgetsGatewayHttp } from "./BudgetsGatewayHttp";

const FINANCE = "/api/v1/finance";
const BUDGETS = `${FINANCE}/budgets`;
const TAUX = { id: "t1", devise: "USD", dateEffet: "2026-11-28", taux: 1.5, source: "COMPTABLE", ajoutePar: "a", ajouteLe: "2026-11-28T14:00:00Z" };
const MONTANTS = { budgetAnnuel: 120000, budgetAuJour: 110000, realise: 276, engage: 0, aPayer: 176, debours: 100, disponible: 119724,
  ecartPourcentage: null, statut: "CONFORME" };
const BUDGET = { id: "b/1", siteId: "camp", siteNom: "Camp", prestataireId: "p", prestataireNom: "Saveurs", exercice: 2026, etat: "APPROUVE",
  periodeDu: "2026-01-01", periodeAu: "2026-12-31", revision: 1, revisionApprouvee: 1, montantAnnuel: 120000, devise: "CAD", version: 2 };
const ECRITURE = { id: "e1", siteId: "camp", siteNom: "Camp", date: "2026-12-02", nature: "COMPTE_A_PAYER", montant: 276, devise: "CAD",
  source: "FACTURE", reference: "F-2026-0001", inscriteLe: "2026-12-02T14:00:00Z" };
const COMPTE = { factureId: "f/1", numero: "F-2026-0001", date: "2026-12-02", fournisseurNom: "Boréal", siteId: "camp", siteNom: "Camp",
  montant: 276, debourse: 100, solde: 176, devise: "CAD" };
const SEMAINE = { semaine: "2026-W49", du: "2026-11-30", au: "2026-12-06", previsionnel: 64000, calcule: 65000, saisi: 64000, realise: 0,
  facteurs: { presences: 1260, repasSansMenu: 0, repasSansPrevision: 0, recettesNonChiffrees: 0, coutsPartiels: 1 } };

const IMPUTATION = { id: "i/1", genre: "ACHAT", source: "RECEPTION", faitId: "r", reference: null, etat: "ABANDONNEE", essais: 6,
  prochainEssai: null, dernierCode: "IllegalStateException", consigneeLe: "2026-12-14T15:00:00Z", repriseLe: null };

function page<T>(elements: readonly T[]) {
  return { elements, page: 2, taille: 20, total: 21, totalPages: 2 };
}

function gateway() {
  const http = new ClientHttpFactice({
    [`${BUDGETS}/references`]: () => ({ exerciceCourant: 2026, aujourdhui: "2026-12-06", semaineCourante: "2026-W49", porteeLimitee: true,
      sites: [{ id: "camp", code: "CAMP", nom: "Camp", prestataireId: null, prestataireNom: null }], prestataires: [{ id: "p", nom: "Saveurs" }],
      frequences: ["MENSUELLE"], parametres: { seuilAvertissement: 5, seuilCritique: 10, version: 0 }, derniereEcriture: null,
      donneesComptables: { connecteurActif: true, dernierChargement: "2026-11-25T05:00:00Z", enRetard: false } }),
    [`${BUDGETS}/consommation?exercice=2026&frequence=MENSUELLE`]: () => ({ exercice: 2026, du: "2026-01-01", au: "2026-12-31",
      aujourdhui: "2026-12-06", partEcoulee: 92.9, devise: "CAD", frequence: "MENSUELLE", seuils: { avertissement: 5, critique: 10 },
      indicateurs: MONTANTS, sites: [{ ...MONTANTS, siteId: "camp", siteCode: "CAMP", siteNom: "Camp", prestataireId: "p",
        prestataireNom: "Saveurs", budgetId: "b/1", etatBudget: "APPROUVE", nonAttribueRealise: 125, nonAttribueEngage: 10,
        parts: [{ budgetId: "b/1", prestataireId: "p", prestataireNom: "Saveurs", du: "2026-01-01", au: "2026-06-30", etatBudget: "APPROUVE",
          budgetAnnuel: 60000, budgetAuJour: 60000, realise: 58000, engage: 0, disponible: 2000, ecartPourcentage: null, statut: "SANS_BUDGET" }] }],
      periodes: [{ code: "2026-M12", du: "2026-12-01", au: "2026-12-31", budget: 10000, realise: 276, engage: 0 }] }),
    [`${BUDGETS}/previsionnel?semaine=2026-W49&siteId=camp`]: () => ({ du: "2026-10-27", au: "2026-12-06", siteId: "camp", estModifiable: true,
      semaines: [{ ...SEMAINE, source: "SAISI" }, { ...SEMAINE, saisi: null, source: "AUTRE" }] }),
    [`PUT ${BUDGETS}/previsionnel/camp/2026-W49`]: () => undefined,
    [`${BUDGETS}?exercice=2026&etat=BROUILLON&page=2&taille=20`]: () => page([BUDGET]),
    [`${BUDGETS}/b%2F1`]: () => ({ budget: BUDGET, montants: Array.from({ length: 12 }, () => 10000), montantsApprouves: null,
      revisions: [{ numero: 1, montantAnnuel: 120000, saisiePar: "a", saisieLe: "2026-01-02", approuveePar: null, approuveeLe: null }] }),
    [BUDGETS]: () => ({ id: "b2", version: 0 }),
    [`PUT ${BUDGETS}/b%2F1`]: () => undefined,
    [`${BUDGETS}/b%2F1/approbation`]: () => undefined,
    [`${BUDGETS}/ecritures?exercice=2026&siteId=camp&nature=DEBOURS&page=2&taille=20`]: () => page([ECRITURE]),
    [`${BUDGETS}/comptes-a-payer?exercice=2026&page=2&taille=20`]: () => page([COMPTE]),
    [`${BUDGETS}/comptes-a-payer/f%2F1/debours`]: () => ({ id: "d1" }),
    [`PUT ${BUDGETS}/parametres`]: () => undefined,
    [`${BUDGETS}/imputations?etat=ABANDONNEE&page=1&taille=20`]: () => ({ ...page([IMPUTATION]), page: 1 }),
    [`${BUDGETS}/imputations?page=1&taille=20`]: () => ({ ...page([]), page: 1, total: 0, totalPages: 0 }),
    [`${BUDGETS}/imputations/i%2F1/relance`]: () => undefined,
    [`${FINANCE}/parametres`]: () => ({ seuilApprobation: 500, deviseTenue: "CAD", version: 3 }),
    [`PUT ${FINANCE}/parametres`]: () => undefined,
    [`${FINANCE}/taux-change?devise=USD&page=1&taille=20`]: () => ({ ...page([TAUX]), page: 1 }),
    [`${FINANCE}/taux-change`]: () => ({ id: "t2" }),
  });
  return { http, budgets: new BudgetsGatewayHttp(http) };
}

describe("BudgetsGatewayHttp", () => {
  it("lit les références de l'écran", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const references = await budgets.lireReferences();

    // Assert
    expect(references).toMatchObject({ exerciceCourant: 2026, porteeLimitee: true, frequences: ["MENSUELLE"], derniereEcriture: null,
      donneesComptables: { connecteurActif: true, dernierChargement: "2026-11-25T05:00:00Z", dernierEchec: null, enRetard: false } });
    expect(references.parametres.version).toBe(0);
  });

  it("lit la consommation sans envoyer les filtres vides", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const consommation = await budgets.lireConsommation({ exercice: 2026, siteId: "", prestataireId: "", frequence: "MENSUELLE" });

    // Assert
    expect(consommation.indicateurs.ecartPourcentage).toBeNull();
    expect(consommation.sites[0]).toMatchObject({ siteId: "camp", budgetId: "b/1", etatBudget: "APPROUVE", statut: "CONFORME",
      nonAttribue: { realise: 125, engage: 10 } });
    expect(consommation.sites[0]?.parts[0]).toMatchObject({ prestataireNom: "Saveurs", du: "2026-01-01", au: "2026-06-30", statut: "SANS_BUDGET" });
    expect(consommation.periodes[0]?.code).toBe("2026-M12");
  });

  it("lit le prévisionnel d'un site, source inconnue ramenée au calculé", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const previsionnel = await budgets.lirePrevisionnel("2026-W49", "camp");

    // Assert
    expect(previsionnel.estModifiable).toBe(true);
    expect(previsionnel.semaines.map((semaine) => semaine.source)).toEqual(["SAISI", "CALCULE"]);
    expect(previsionnel.semaines[0]?.facteurs.presences).toBe(1260);
  });

  it("remplace le prévisionnel saisi d'une semaine, montant converti", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    await budgets.saisirPrevisionnel("camp", "2026-W49", "64000,5");

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BUDGETS}/previsionnel/camp/2026-W49`, corps: { montant: 64000.5 } });
  });

  it("liste une page de budgets et lit un budget sans montants approuvés", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const liste = await budgets.listerBudgets({ exercice: 2026, siteId: "", etat: "BROUILLON" }, 2);

    // Assert
    expect(liste).toMatchObject({ page: 2, totalPages: 2, total: 21 });
    expect(liste.elements[0]?.etat).toBe("APPROUVE");
    const detail = await budgets.lireBudget("b/1");
    expect(detail.montants).toHaveLength(12);
    expect(detail.montantsApprouves).toBeNull();
    expect(detail.revisions[0]?.approuveePar).toBeNull();
  });

  it("lit les montants approuvés quand il y en a", async () => {
    // Arrange
    const approuves = Array.from({ length: 12 }, () => 9000);
    const http = new ClientHttpFactice({ [`${BUDGETS}/b1`]: () => ({ budget: { ...BUDGET, id: "b1" }, montants: approuves,
      montantsApprouves: approuves, revisions: [] }) });

    // Act
    const detail = await new BudgetsGatewayHttp(http).lireBudget("b1");

    // Assert
    expect(detail.montantsApprouves).toEqual(approuves);
  });

  it("crée un budget : identifiants et montants convertis, champs vides (dont une borne de période) envoyés à null", async () => {
    // Arrange
    const { http, budgets } = gateway();
    const montants = ["10000", "", ...Array.from({ length: 10 }, () => "1,5")];

    // Act
    const cree = await budgets.creerBudget({ siteId: " camp ", prestataireId: "", exercice: "2027", montants, du: "2027-07-01",
      au: "" });

    // Assert
    expect(cree).toEqual({ id: "b2" });
    expect(http.appels.at(-1)).toEqual({ chemin: BUDGETS, corps: { siteId: "camp", prestataireId: null, exercice: 2027,
      montants: [10000, null, ...Array.from({ length: 10 }, () => 1.5)], du: "2027-07-01", au: null } });
  });

  it("révise puis approuve un budget en envoyant la version attendue", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    await budgets.reviserBudget("b/1", ["1", "2"], 2);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BUDGETS}/b%2F1`, corps: { montants: [1, 2] }, version: 2 });
    await budgets.approuverBudget("b/1", 3);
    expect(http.appels.at(-1)).toEqual({ chemin: `${BUDGETS}/b%2F1/approbation`, corps: undefined, version: 3 });
  });

  it("liste le journal des écritures et les comptes à payer", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const ecritures = await budgets.listerEcritures({ exercice: 2026, siteId: "camp", nature: "DEBOURS" }, 2);

    // Assert
    expect(ecritures.elements[0]).toMatchObject({ nature: "COMPTE_A_PAYER", reference: "F-2026-0001" });
    const comptes = await budgets.listerComptesAPayer(2026, "", 2);
    expect(comptes.elements).toEqual([COMPTE]);
  });

  it("enregistre un débours, référence vide envoyée à null", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    const cree = await budgets.saisirDebours("f/1", { date: "2026-12-05", montant: "120,5", reference: " " });

    // Assert
    expect(cree).toEqual({ id: "d1" });
    expect(http.appels.at(-1)).toEqual({ chemin: `${BUDGETS}/comptes-a-payer/f%2F1/debours`,
      corps: { date: "2026-12-05", montant: 120.5, reference: null } });
  });

  it("remplace les seuils d'alerte en envoyant la version attendue", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    await budgets.remplacerParametres({ seuilAvertissement: "5", seuilCritique: "" }, 0);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BUDGETS}/parametres`, corps: { seuilAvertissement: 5, seuilCritique: null }, version: 0 });
  });

  it("liste la file de reprise filtrée ou non et relance une imputation", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    const lues = await Promise.all([budgets.listerImputations("ABANDONNEE", 1), budgets.listerImputations("", 1),
      budgets.relancerImputation("i/1")]);

    // Assert
    expect(lues.slice(0, 2).map((lue) => (lue === undefined ? [] : lue.elements))).toEqual([[IMPUTATION], []]);
    expect(http.appels.at(-1)).toEqual({ chemin: `${BUDGETS}/imputations/i%2F1/relance`, corps: undefined });
  });

  it("lit la devise de tenue puis la remplace en renvoyant le seuil sur la version lue (VF-44)", async () => {
    // Arrange
    const { http, budgets } = gateway();
    const parametres = await budgets.lireDevises();

    // Act
    await budgets.remplacerDeviseTenue(" eur ", parametres);

    // Assert
    expect(parametres).toEqual({ deviseTenue: "CAD", seuilApprobation: 500, version: 3 });
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${FINANCE}/parametres`, corps: { seuilApprobation: 500, deviseTenue: "EUR" }, version: 3 });
  });

  it("liste les taux de change d'une devise", async () => {
    // Arrange
    const { budgets } = gateway();

    // Act
    const taux = await budgets.listerTauxChange("USD", 1);

    // Assert
    expect(taux.elements).toEqual([TAUX]);
  });

  it("ajoute un taux en majuscules et envoie nuls les champs vides pour que le serveur les nomme", async () => {
    // Arrange
    const { http, budgets } = gateway();

    // Act
    const cree = await budgets.ajouterTauxChange({ devise: " usd", dateEffet: "", taux: "" });

    // Assert
    expect(cree).toEqual({ id: "t2" });
    expect(http.appels.at(-1)).toEqual({ chemin: `${FINANCE}/taux-change`, corps: { devise: "USD", dateEffet: null, taux: null } });
  });
});
