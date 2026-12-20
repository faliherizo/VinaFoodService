import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const PERIODE = { debut: "2026-12-01", fin: "2026-12-31" };
const INDICATEUR = { code: "PERTES", unite: "MONTANT", horizon: "PERIODE", etat: "DISPONIBLE", motif: null, periode: PERIODE,
  periodeComparee: { debut: "2026-11-01", fin: "2026-11-30" }, nombreSites: 1, valeur: 12, valeurComparee: 8, partiel: false,
  facteurs: [{ code: "PERTES_NON_VALORISEES", valeur: 0 }], parSite: [{ siteId: "s", nom: null, valeur: 12 }] };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/pilotage/tableau-de-bord": () => ({ profil: null, periode: PERIODE, periodeComparee: null, siteId: null }),
    "/api/v1/pilotage/tableau-de-bord?profil=DIRECTION&siteId=s": () => ({ profil: "DIRECTION", profils: ["TERRAIN", "AUTRE", "DIRECTION"],
      periode: PERIODE, periodeComparee: INDICATEUR.periodeComparee, siteId: "s", sites: [{ id: "s", nom: null }],
      indicateurs: [INDICATEUR, { ...INDICATEUR, code: "X", unite: "INCONNUE", horizon: "INCONNU", etat: "INDISPONIBLE",
        motif: "pilotage.indicateur.indisponible", valeur: null, facteurs: undefined, parSite: undefined },
      { ...INDICATEUR, code: "BUDGET", unite: "POURCENTAGE", horizon: "INSTANT", valeur: 87.5, devise: "EUR" }], composition: "Direction" }),
  });
  return new PilotageGatewayHttp(http);
}

describe("PilotageGatewayHttp — tableau de bord", () => {
  it("demande le choix du serveur sans paramètre et rend un tableau vide", async () => {
    // Act
    const tableau = await gateway().tableauDeBord({ profil: null, siteId: null });

    // Assert
    expect(tableau).toEqual({ profil: null, profils: [], periode: PERIODE, periodeComparee: null, siteId: null, sites: [], indicateurs: [],
      composition: null });
  });

  it("transmet le profil et le site, ne retient que les profils connus et lit chaque indicateur", async () => {
    // Act
    const tableau = await gateway().tableauDeBord({ profil: "DIRECTION", siteId: "s" });

    // Assert
    expect(tableau.profils).toEqual(["TERRAIN", "DIRECTION"]);
    expect(tableau.sites).toEqual([{ id: "s", nom: "" }]);
    expect(tableau.indicateurs[0]).toMatchObject({ code: "PERTES", unite: "MONTANT", horizon: "PERIODE", disponible: true, valeur: 12,
      parSite: [{ siteId: "s", nom: "", valeur: 12 }] });
    expect(tableau.indicateurs[1]).toMatchObject({ unite: "NOMBRE", horizon: "INSTANT", disponible: false,
      motif: "pilotage.indicateur.indisponible", facteurs: [], parSite: [], devise: null });
    expect(tableau.indicateurs[2]).toMatchObject({ code: "BUDGET", unite: "POURCENTAGE", valeur: 87.5, devise: "EUR" });
    expect(tableau.composition).toBe("Direction");
  });
});
