import { expect, test } from "@playwright/test";
import { VF26 } from "../src/donnees";

const SCIM_JSON = "application/scim+json";

/**
 * VF-26 — relais du point SCIM par le client (nginx de la pile conteneurisée, 5196 → 8123 ; proxy Vite en local) : le service de
 * provisionnement du client appelle l'origine publique, jamais l'API directement. Sans relais, /scim/v2/** rendrait index.html. Aucune
 * session : un jeton absent ou faux est refusé en 401 au format SCIM (RFC 7644 §3.12), avec les en-têtes de sécurité du client.
 */
test.describe("VF-26 — relais du point SCIM", () => {
  test("sans jeton, le point SCIM répond en SCIM (401), pas par la page du client", async ({ request }) => {
    // Act
    const reponse = await request.get(VF26.scim.configuration);

    // Assert
    expect(reponse.status()).toBe(401);
    expect(reponse.headers()["content-type"]).toContain(SCIM_JSON);
    expect(reponse.headers()["x-content-type-options"]).toBe("nosniff");
    expect(await reponse.json()).toMatchObject({ status: "401" });
  });

  test("un jeton SCIM faux est refusé (401) sans révéler pourquoi", async ({ request }) => {
    // Act
    const reponse = await request.get(VF26.scim.utilisateurs, { headers: { Authorization: `Bearer ${VF26.scim.jetonFactice}` } });

    // Assert
    expect(reponse.status()).toBe(401);
    expect(reponse.headers()["content-type"]).toContain(SCIM_JSON);
    expect(await reponse.text()).not.toContain(VF26.scim.jetonFactice);
  });
});
