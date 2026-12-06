import { describe, expect, it } from "vitest";
import type { ConnecteurFournisseur } from "../modele/Echanges";
import { basculerCapacite, estRelancable, etatConnecteur, hotesSaisis, instantDe } from "./echanges";

const MAINTENANT = new Date("2026-12-06T12:00:00Z");
const CONNECTEUR: ConnecteurFournisseur = { fournisseur: "f", fournisseurCode: "F", fournisseurNom: "Fictif", version: 1,
  reglage: { protocole: "demonstration", adresse: null, secret: null, capacites: ["PRIX"], frequenceHeures: 0, actif: true },
  sante: { dernierSucces: null, dernierEchec: null, dernierCode: null, echecsConsecutifs: 0, ouvertJusqua: null, prochainTirage: null,
    quarantaine: 0 } };

function avec(reglage: Partial<ConnecteurFournisseur["reglage"]>, sante: Partial<ConnecteurFournisseur["sante"]>): ConnecteurFournisseur {
  return { ...CONNECTEUR, reglage: { ...CONNECTEUR.reglage, ...reglage }, sante: { ...CONNECTEUR.sante, ...sante } };
}

describe("règles des échanges fournisseurs", () => {
  it("dit un connecteur inactif, suspendu, en erreur ou actif", () => {
    // Act
    const etats = [avec({ actif: false }, {}), avec({}, { ouvertJusqua: "2026-12-06T12:10:00Z", echecsConsecutifs: 3 }),
      avec({}, { ouvertJusqua: "2026-12-06T11:00:00Z", echecsConsecutifs: 3 }), CONNECTEUR].map((connecteur) =>
      etatConnecteur(connecteur, MAINTENANT));

    // Assert
    expect(etats).toEqual(["INACTIF", "SUSPENDU", "EN_ERREUR", "ACTIF"]);
  });

  it("lit les hôtes saisis un par ligne, en minuscules et sans doublon", () => {
    // Act
    const hotes = hotesSaisis(" API.Fictif.example\n\n*.autre.example, api.fictif.example  ");

    // Assert
    expect(hotes).toEqual(["api.fictif.example", "*.autre.example"]);
  });

  it("ne relance qu'un envoi abandonné", () => {
    // Act
    const relancables = (["EN_ATTENTE", "ENVOYE", "ABANDONNE"] as const).map(estRelancable);

    // Assert
    expect(relancables).toEqual([false, false, true]);
  });

  it("ajoute ou retire une capacité dans l'ordre prix, bons, avis", () => {
    // Act
    const capacites = [basculerCapacite(["AVIS"], "PRIX"), basculerCapacite(["PRIX", "BONS"], "PRIX")];

    // Assert
    expect(capacites).toEqual([["PRIX", "AVIS"], ["BONS"]]);
  });

  it("écrit un instant, un tiret en son absence, et garde tel quel un instant illisible", () => {
    // Act
    const textes = [instantDe(null, "fr-CA"), instantDe("illisible", "fr-CA"), instantDe("2026-12-06T12:00:00Z", "fr-CA")];

    // Assert
    expect(textes.slice(0, 2)).toEqual(["—", "illisible"]);
    expect(textes[2]).toMatch(/2026-12-06/);
  });
});
