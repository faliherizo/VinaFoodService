import { expect, test, type APIRequestContext } from "../src/session";
import { ADRESSE_API, jeton, jetonPlateforme, jetonSujet, valeurUnique } from "../src/api";
import { MT01 } from "../src/donnees";

const LOCATAIRES = `${ADRESSE_API}/api/v1/plateforme/locataires`;

const ACCES_ROLES = `${ADRESSE_API}/api/v1/acces/roles`;

function administrateurInitial(tenant: string) {
  return { Authorization: `Bearer ${jetonSujet(tenant, MT01.locataire.administrateurInitial)}` };
}

function operateur() {
  return { Authorization: `Bearer ${jetonPlateforme()}` };
}

async function inscrire(request: APIRequestContext): Promise<string> {
  const reponse = await request.post(LOCATAIRES, { headers: operateur(),
    data: { ...MT01.locataire, code: valeurUnique(MT01.locataire.gabaritCode), gabaritCode: undefined } });
  expect(reponse.status()).toBe(201);
  return ((await reponse.json()) as { id: string }).id;
}

/** MT-01 — console plateforme et contrôle du tenant actif, par l'API (l'écran viendra avec MT-01 bis). */
test.describe("MT-01 — provisionner et gérer un tenant", () => {
  test("un tenant inscrit est actif et son administrateur initial est servi (CA-1, MT-07 CA-5)", async ({ request }) => {
    // Arrange
    const id = await inscrire(request);

    // Act
    const reponse = await request.get(ACCES_ROLES, { headers: administrateurInitial(id) });

    // Assert
    expect(reponse.status()).toBe(200);
  });

  test("un tenant suspendu est refusé, puis servi de nouveau après réactivation (CA-3)", async ({ request }) => {
    // Arrange
    const id = await inscrire(request);
    await request.post(`${LOCATAIRES}/${id}/suspension`, { headers: operateur(), data: { motif: MT01.motifSuspension } });
    const suspendu = await request.get(ACCES_ROLES, { headers: administrateurInitial(id) });
    expect(suspendu.status()).toBe(401);
    await request.post(`${LOCATAIRES}/${id}/reactivation`, { headers: operateur() });

    // Act
    const reponse = await request.get(ACCES_ROLES, { headers: administrateurInitial(id) });

    // Assert
    expect(reponse.status()).toBe(200);
  });

  test("un tenant non inscrit est refusé (CA-4)", async ({ request }) => {
    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/installations`,
      { headers: { Authorization: `Bearer ${jeton(crypto.randomUUID())}` } });

    // Assert
    expect(reponse.status()).toBe(401);
  });

  test("un jeton de tenant n'accède pas à la console plateforme (CA-5)", async ({ request }) => {
    // Act
    const reponse = await request.get(LOCATAIRES, { headers: { Authorization: `Bearer ${jeton(MT01.tenantDemo)}` } });

    // Assert
    expect(reponse.status()).toBe(403);
  });
});
