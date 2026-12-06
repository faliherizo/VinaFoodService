import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { AuditGatewayHttp } from "./AuditGatewayHttp";

const ENTREE = { rang: 2, horodatage: "2026-11-12T13:00:00Z", acteur: "admin", domaine: "referentiel.catalogue.creer", objet: "c-1",
  version: 1, contenu: { code: "programme" }, empreinte: "ab" };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/audit/configuration?famille=referentiel&page=1": () => ({ elements: [ENTREE], page: 1, totalPages: 1, total: 1 }),
    "/api/v1/audit/configuration/versions?famille=laboratoire.parametres&objet=i%2F1&page=2": () => ({ elements: [{ entree: ENTREE,
      ecarts: [{ chemin: "code", nature: "AJOUT", apres: "x" }, { chemin: "nom", nature: "RETRAIT", avant: "y", apres: null }] }],
    page: 2, totalPages: 2, total: 21 }),
    "/api/v1/audit/configuration/verification": () => ({ estIntegre: true, entrees: 2 }),
    "/api/v1/audit/configuration/exports": () => "rang;acteur",
    "/api/v1/audit/saisies?nature=production.repas&page=2&taille=20": () => ({ elements: [{ id: "t", nature: "production.repas", objet: "o",
      contenu: {}, saisieLe: "2026-12-04T13:05:00Z", auteur: { roles: ["Chef"] } }, { id: "u", nature: "production.repas", objet: "p",
      siteId: "s", jour: "2026-12-03", valeur: 12, contenu: { portions: "12" }, saisieLe: "2026-12-04T13:06:00Z", auteur: { nom: "Line", roles: [] } }],
    page: 2, totalPages: 2, total: 22 }),
  });
  return { http, audit: new AuditGatewayHttp(http) };
}

describe("AuditGatewayHttp", () => {
  it("lit le journal en n'envoyant que les filtres saisis", async () => {
    // Arrange
    const { audit } = gateway();

    // Act
    const page = await audit.lister({ famille: "referentiel", acteur: " ", debut: "", fin: "" }, 1);

    // Assert
    expect(page.elements[0]?.objet).toBe("c-1");
  });

  it("lit les versions et rend explicites les valeurs absentes", async () => {
    // Arrange
    const { audit } = gateway();

    // Act
    const page = await audit.versions("laboratoire.parametres", "i/1", 2);

    // Assert
    expect(page.elements[0]?.ecarts).toEqual([{ chemin: "code", nature: "AJOUT", avant: null, apres: "x" },
      { chemin: "nom", nature: "RETRAIT", avant: "y", apres: null }]);
  });

  it("vérifie la chaîne et exporte sans champ vide", async () => {
    // Arrange
    const { http, audit } = gateway();

    // Act
    const [verification, fichier] = await Promise.all([audit.verifier(), audit.exporter({ debut: "2026-11-01", fin: "", format: "CSV" })]);

    // Assert
    expect(verification).toEqual({ estIntegre: true, entrees: 2, premierRangAltere: null });
    expect(await fichier.contenu.text()).toBe("rang;acteur");
    expect(http.appels.at(-1)?.corps).toEqual({ debut: "2026-11-01", format: "CSV" });
  });

  it("lit les consultations et l'isolement, puis demande le dossier de preuves", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/audit/consultations?acteur=admin-1&page=2": () => ({ elements: [], page: 2, totalPages: 2, total: 21 }),
      "/api/v1/audit/isolement": () => ({ estConforme: true, roleSansContournement: true, tables: [], inspecteLe: "2026-11-12T21:00:00Z" }),
      "/api/v1/audit/preuves": () => "zip",
    });
    const audit = new AuditGatewayHttp(http);

    // Act
    const [consultations, isolement, dossier] = await Promise.all([audit.consultations({ acteur: "admin-1", debut: "", fin: "" }, 2),
      audit.isolement(), audit.dossierPreuves("2026-11-01", "")]);

    // Assert
    expect(consultations.total).toBe(21);
    expect(isolement.estConforme).toBe(true);
    expect(dossier.nom).toBe("preuves");
    expect(http.appels.at(-1)?.corps).toEqual({ debut: "2026-11-01" });
  });

  it("lit le journal des saisies en n'envoyant que les critères saisis et rend explicites les valeurs absentes", async () => {
    // Arrange
    const { audit } = gateway();

    // Act
    const page = await audit.saisies({ nature: "production.repas", objet: "", debut: "", fin: "" }, 2, 20);

    // Assert
    expect(page.elements).toEqual([
      { id: "t", nature: "production.repas", objet: "o", siteId: null, jour: null, valeur: null, contenu: {}, saisieLe: "2026-12-04T13:05:00Z",
        auteur: { nom: null, roles: ["Chef"] } },
      { id: "u", nature: "production.repas", objet: "p", siteId: "s", jour: "2026-12-03", valeur: 12, contenu: { portions: "12" },
        saisieLe: "2026-12-04T13:06:00Z", auteur: { nom: "Line", roles: [] } },
    ]);
    expect(page.total).toBe(22);
  });
});
