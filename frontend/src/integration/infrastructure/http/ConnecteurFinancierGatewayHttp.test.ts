import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PROFIL_ODATA_DEFAUT } from "../../../test/ConnecteurFinancierMemoire";
import { REGLAGE_INITIAL } from "../../domaine/regle/connecteurFinancier";
import { ConnecteurFinancierGatewayHttp } from "./ConnecteurFinancierGatewayHttp";

const R = "/api/v1/integration/financier";
const CONNECTEUR_DTO = {
  reglage: { protocole: "demonstration", capacites: ["BUDGETS"], frequenceBudgetsHeures: 24, frequenceFacturesHeures: 168, actif: true },
  sante: { echecsConsecutifs: 0 }, prochains: { budgets: "2026-12-07T05:00:00Z" }, fraicheur: { enRetard: false }, version: 3 };
const CHARGEMENT_DTO = { id: "g/1", type: "BUDGETS", declenchement: "MANUEL", debut: "2026-12-06T10:00:00Z", fin: "2026-12-06T10:00:01Z",
  compteurs: { lues: 2, importees: 1, dejaPresentes: 0, rejetees: 1 } };

const PROFIL_DTO = { collections: { ...PROFIL_ODATA_DEFAUT.collections }, champs: { ...PROFIL_ODATA_DEFAUT.champs },
  filtreIncremental: "LastChangeDateTime", envoiSecret: "BASIC", version: 0 };

function page<T>(elements: readonly T[]) {
  return { elements, page: 1, taille: 10, total: elements.length, totalPages: 1 };
}

function gateway(lireConnecteur: () => unknown = () => CONNECTEUR_DTO) {
  const http = new ClientHttpFactice({
    [`${R}/connecteur`]: lireConnecteur,
    [`PUT ${R}/connecteur`]: () => CONNECTEUR_DTO,
    [`${R}/protocoles`]: () => ["demonstration", "sap-btp-odata"],
    [`${R}/connecteur/test`]: () => ({ type: "TEST", resultat: "SUCCES" }),
    [`${R}/connecteur/profil`]: () => PROFIL_DTO,
    [`PUT ${R}/connecteur/profil`]: () => ({ ...PROFIL_DTO, envoiSecret: "CORPS", version: 1 }),
    [`${R}/chargements?type=BUDGETS`]: () => CHARGEMENT_DTO,
    [`${R}/chargements?type=FACTURES&complet=true`]: () => ({ ...CHARGEMENT_DTO, type: "FACTURES" }),
    [`${R}/correspondances?type=FOURNISSEUR&page=2&taille=10`]: () => page([{ type: "FOURNISSEUR", code: "F100", interne: "f" }]),
    [`${R}/correspondances?page=1&taille=10`]: () => page([]),
    [`PUT ${R}/correspondances`]: () => ({ type: "FOURNISSEUR", code: "F100", interne: "f" }),
    [`DELETE ${R}/correspondances?type=CENTRE_COUTS&code=CC+1`]: () => "",
    [`${R}/objets-internes?type=CENTRE_COUTS`]: () => [{ id: "s", code: "S-01", nom: "Site fictif" }],
    [`${R}/envois?etat=ABANDONNE&page=1&taille=10`]: () => page([{ id: "e/1", type: "ENGAGEMENT", fait: "x", reference: "C-2026-0001",
      suivi: { etat: "ABANDONNE", essais: 6, dernierCode: "integration.comptable.refus-systeme", programmeLe: "2026-12-06T10:00:00Z" } }]),
    [`${R}/envois/e%2F1/relance`]: () => "",
    [`${R}/chargements?page=1&taille=10`]: () => page([{ ...CHARGEMENT_DTO, echec: "integration.comptable.refus-systeme" }]),
    [`${R}/chargements/g%2F1/rejets?page=1&taille=10`]: () => page([{ rang: 2, reference: "BUD-X", motif: "integration.comptable.x" },
      { rang: 3, motif: "integration.comptable.y" }]),
  });
  return { http, financier: new ConnecteurFinancierGatewayHttp(http) };
}

describe("ConnecteurFinancierGatewayHttp", () => {
  it("lit le connecteur, absences ramenées à null", async () => {
    // Arrange
    const { financier } = gateway();

    // Act
    const connecteur = await financier.lireConnecteur();

    // Assert
    expect(connecteur).toEqual({
      reglage: { protocole: "demonstration", adresse: null, jeton: null, secret: null, capacites: ["BUDGETS"], frequenceBudgetsHeures: 24,
        frequenceFacturesHeures: 168, actif: true },
      sante: { dernierSucces: null, dernierEchec: null, dernierCode: null, echecsConsecutifs: 0, ouvertJusqua: null },
      prochains: { budgets: "2026-12-07T05:00:00Z", factures: null, paiements: null },
      fraicheur: { dernierChargement: null, dernierEchec: null, enRetard: false }, version: 3 });
  });

  it("rend null quand aucun connecteur n'est réglé", async () => {
    // Arrange
    const { financier } = gateway(() => { throw new ErreurApi(404, "integration.comptable.connecteur-introuvable"); });

    // Act
    const connecteur = await financier.lireConnecteur();

    // Assert
    expect(connecteur).toBeNull();
  });

  it("laisse passer toute autre erreur de lecture", async () => {
    // Arrange
    const { financier } = gateway(() => { throw new ErreurApi(403, "commun.erreur.interdit"); });

    // Act & Assert
    await expect(financier.lireConnecteur()).rejects.toThrow("commun.erreur.interdit");
  });

  it("règle le connecteur sur la version lue", async () => {
    // Arrange
    const { financier, http } = gateway();

    // Act
    await financier.regler(REGLAGE_INITIAL, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${R}/connecteur`, corps: REGLAGE_INITIAL, version: 3 }]);
  });

  it("lit le profil OData puis le remplace sur la version lue, sans la version dans le corps (VF-47)", async () => {
    // Arrange
    const { financier, http } = gateway();
    const lu = await financier.lireProfilOData();

    // Act
    const remplace = await financier.remplacerProfilOData({ ...lu, envoiSecret: "CORPS" });

    // Assert
    expect(lu).toEqual(PROFIL_ODATA_DEFAUT);
    expect(remplace).toMatchObject({ envoiSecret: "CORPS", version: 1 });
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${R}/connecteur/profil`, corps: { collections: PROFIL_ODATA_DEFAUT.collections,
      champs: PROFIL_ODATA_DEFAUT.champs, filtreIncremental: "LastChangeDateTime", envoiSecret: "CORPS" }, version: 0 });
  });

  it("rend les collections absentes nommées par l'essai (VF-47)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${R}/connecteur/test`]: () => ({ type: "TEST", resultat: "ECHEC",
      code: "integration.profil.collections-absentes", absentes: ["Commitments"] }) });

    // Act
    const essai = await new ConnecteurFinancierGatewayHttp(http).tester();

    // Assert
    expect(essai).toEqual({ type: "TEST", resultat: "ECHEC", code: "integration.profil.collections-absentes", lignes: null,
      enQuarantaine: null, absentes: ["Commitments"] });
  });

  it("lit les stratégies, teste et charge à la demande", async () => {
    // Arrange
    const { financier } = gateway();

    // Act
    const lus = await Promise.all([financier.listerProtocoles(), financier.tester(), financier.charger("BUDGETS", false)]);

    // Assert
    expect(lus).toEqual([["demonstration", "sap-btp-odata"], { type: "TEST", resultat: "SUCCES", code: null, lignes: null,
      enQuarantaine: null }, { id: "g/1", type: "BUDGETS", declenchement: "MANUEL", fin: "2026-12-06T10:00:01Z", echec: null, lues: 2,
      importees: 1, dejaPresentes: 0, rejetees: 1 }]);
  });

  it("recharge tout l'échange sans repère quand le chargement est complet", async () => {
    // Arrange
    const { financier } = gateway();

    // Act
    const chargement = await financier.charger("FACTURES", true);

    // Assert
    expect(chargement.type).toBe("FACTURES");
  });

  it("lit les correspondances filtrées ou non, et les objets internes", async () => {
    // Arrange
    const { financier } = gateway();

    // Act
    const lus = await Promise.all([financier.listerCorrespondances("FOURNISSEUR", 2), financier.listerCorrespondances("", 1),
      financier.listerObjets("CENTRE_COUTS")]);

    // Assert
    expect(lus.map((lu) => ("elements" in lu ? lu.elements : lu))).toEqual([[{ type: "FOURNISSEUR", code: "F100", interne: "f" }], [],
      [{ id: "s", code: "S-01", nom: "Site fictif" }]]);
  });

  it("définit puis retire une correspondance", async () => {
    // Arrange
    const { financier, http } = gateway();

    // Act
    await Promise.all([financier.definirCorrespondance({ type: "FOURNISSEUR", code: "F100", interne: "f" }),
      financier.retirerCorrespondance("CENTRE_COUTS", "CC 1")]);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${R}/correspondances`, corps: { type: "FOURNISSEUR", code: "F100", interne: "f" } },
      { chemin: `DELETE ${R}/correspondances?type=CENTRE_COUTS&code=CC+1` }]);
  });

  it("lit la boîte d'envoi et relance un envoi", async () => {
    // Arrange
    const { financier, http } = gateway();

    // Act
    const [envois] = await Promise.all([financier.listerEnvois("ABANDONNE", 1), financier.relancerEnvoi("e/1")]);

    // Assert
    expect([envois.elements, http.appels.at(-1)?.chemin]).toEqual([[{ id: "e/1", type: "ENGAGEMENT", reference: "C-2026-0001",
      etat: "ABANDONNE", essais: 6, prochainEssai: null, dernierCode: "integration.comptable.refus-systeme",
      programmeLe: "2026-12-06T10:00:00Z", envoyeLe: null }], `${R}/envois/e%2F1/relance`]);
  });

  it("lit les chargements et leur quarantaine", async () => {
    // Arrange
    const { financier } = gateway();

    // Act
    const lus = await Promise.all([financier.listerChargements(1), financier.listerRejets("g/1", 1)]);

    // Assert
    expect([lus[0].elements[0]?.echec, lus[1].elements]).toEqual(["integration.comptable.refus-systeme", [
      { rang: 2, reference: "BUD-X", motif: "integration.comptable.x" }, { rang: 3, reference: null, motif: "integration.comptable.y" }]]);
  });
});
