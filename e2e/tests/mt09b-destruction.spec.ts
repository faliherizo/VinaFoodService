import { expect, test } from "../src/session";
import { ADRESSE_API, jetonOperateur, valeurUnique } from "../src/api";
import { MT09B } from "../src/donnees";

const LOCATAIRES = `${ADRESSE_API}/api/v1/plateforme/locataires`;

/** MT-09 b — destruction d'un tenant fictif par la console plateforme, par l'API (l'écran viendra avec MT-01 bis). */
test.describe("MT-09 b — destruction attestée d'un tenant", () => {
  test("la destruction approuvée par une autre personne est attestée, le tenant ne se réactive plus (CA-2 à CA-4)", async ({ request }) => {
    // Arrange
    const demandeur = { Authorization: `Bearer ${jetonOperateur(MT09B.demandeur, MT09B.permissions)}` };
    const approbateur = { Authorization: `Bearer ${jetonOperateur(MT09B.approbateur, MT09B.permissions)}` };
    const code = valeurUnique(MT09B.gabaritCode);
    const inscription = await request.post(LOCATAIRES, { headers: demandeur, data: { ...MT09B.locataire, code } });
    const { id } = (await inscription.json()) as { id: string };
    await request.post(`${LOCATAIRES}/${id}/suspension`, { headers: demandeur, data: { motif: MT09B.motifSuspension } });
    await request.post(`${LOCATAIRES}/${id}/destruction`, { headers: demandeur, data: { motif: MT09B.motifDestruction, codeConfirmation: code } });
    const parLeDemandeur = await request.post(`${LOCATAIRES}/${id}/destruction/approbation`, { headers: demandeur });
    expect(((await parLeDemandeur.json()) as { code: string }).code).toBe(MT09B.attendus.memePersonne);

    // Act
    const approbation = await request.post(`${LOCATAIRES}/${id}/destruction/approbation`, { headers: approbateur });

    // Assert
    expect(approbation.status()).toBe(200);
    const { attestation } = (await approbation.json()) as { attestation: { approbateur: string; empreinte: string } };
    expect(attestation.approbateur).toBe(MT09B.approbateur);
    expect(attestation.empreinte).toMatch(/^[0-9a-f]{64}$/);
    const reactivation = await request.post(`${LOCATAIRES}/${id}/reactivation`, { headers: demandeur });
    expect(((await reactivation.json()) as { code: string }).code).toBe(MT09B.attendus.detruit);
  });
});
