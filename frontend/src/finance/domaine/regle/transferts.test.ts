import { describe, expect, it } from "vitest";
import type { DetailTransfert, SiteTransfert, Transfert, ValeurReference } from "../modele/Finance";
import { aUnEcart, autreSite, estAAnnuler, estADecider, estARecevoir, libelleReference, nomSite } from "./transferts";

const TRANSFERT: Transfert = { id: "t1", numero: "T-2026-0001", nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "caf",
  typeChargeId: "type", etat: "EN_TRANSIT", valeur: 9, chargeInterne: null,
  contenu: { premierObjet: "Farine", premiereQuantite: 5, premiereUniteId: "kg", nombreLignes: 1 }, envoyeLe: "2026-12-04T14:00:00Z" };
const DETAIL: DetailTransfert = { transfert: TRANSFERT, lignes: [{ rang: 1, objetId: "farine", objetNom: "Farine", uniteId: "kg", quantite: 5,
  quantiteRecue: null, coutUnitaire: 1.8, valeur: 9, lots: [] }], actes: { envoi: { par: "chef", le: "2026-12-04T14:00:00Z" }, decision: null,
  motifRefus: null, reception: null, motifEcart: null, annulation: null, motifAnnulation: null }, chargeInterne: null, version: 0 };

describe("règles des transferts intersites", () => {
  it("libelle une valeur dans la langue, puis en fr-CA, puis par son code", () => {
    // Arrange
    const valeurs: readonly ValeurReference[] = [{ id: "a", code: "A", libelles: { "fr-CA": "Alpha", "en-CA": "Alpha EN" }, enVigueur: true },
      { id: "b", code: "B", libelles: { "en-CA": "Beta" }, enVigueur: true }, { id: "c", code: "C", libelles: {}, enVigueur: true }];

    // Act
    const libelles = [libelleReference(valeurs, "a", "en-CA"), libelleReference(valeurs, "a", "es"), libelleReference(valeurs, "c", "fr-CA"),
      libelleReference(valeurs, "z", "fr-CA"), libelleReference(valeurs, null, "fr-CA")];

    // Assert
    expect(libelles).toEqual(["Alpha EN", "Alpha", "C", "", ""]);
  });

  it("nomme un site connu par son code et son nom, un site inconnu par son identifiant", () => {
    // Arrange
    const sites: readonly SiteTransfert[] = [{ id: "camp", code: "CAMP", nom: "Camp nord", actif: true, lisible: true, emetteur: true }];

    // Act
    const noms = [nomSite(sites, "camp"), nomSite(sites, "ailleurs")];

    // Assert
    expect(noms).toEqual(["CAMP — Camp nord", "ailleurs"]);
  });

  it("voit l'autre site et les actions permises depuis le site de travail", () => {
    // Act
    const vus = [autreSite(TRANSFERT, "camp"), autreSite(TRANSFERT, "caf")];

    // Assert
    expect(vus).toEqual(["caf", "camp"]);
    expect(estARecevoir(TRANSFERT, "caf")).toBe(true);
    expect(estARecevoir(TRANSFERT, "camp")).toBe(false);
    expect(estARecevoir({ ...TRANSFERT, etat: "RECU" }, "caf")).toBe(false);
    expect(estADecider({ ...TRANSFERT, etat: "A_APPROUVER" }, "camp")).toBe(true);
    expect(estADecider({ ...TRANSFERT, etat: "A_APPROUVER" }, "caf")).toBe(false);
    expect(estADecider(TRANSFERT, "camp")).toBe(false);
  });

  it("annule un transfert en transit depuis l'émetteur ou le bénéficiaire, jamais depuis un autre site ni dans un autre état", () => {
    // Act
    const annulables = [estAAnnuler(TRANSFERT, "camp"), estAAnnuler(TRANSFERT, "caf"), estAAnnuler(TRANSFERT, "ailleurs"),
      estAAnnuler({ ...TRANSFERT, etat: "RECU" }, "camp"), estAAnnuler({ ...TRANSFERT, etat: "A_APPROUVER" }, "camp"),
      estAAnnuler({ ...TRANSFERT, etat: "ANNULE" }, "caf")];

    // Assert
    expect(annulables).toEqual([true, true, false, false, false, false]);
  });

  it("repère un écart entre quantités envoyées et reçues", () => {
    // Act
    const ecarts = [aUnEcart(DETAIL, { quantitesRecues: ["4,5"], motif: "" }), aUnEcart(DETAIL, { quantitesRecues: ["5"], motif: "" }),
      aUnEcart(DETAIL, { quantitesRecues: ["abc"], motif: "" }), aUnEcart(DETAIL, { quantitesRecues: [], motif: "" })];

    // Assert
    expect(ecarts).toEqual([true, false, false, true]);
  });
});
