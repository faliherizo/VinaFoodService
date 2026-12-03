import { test as base } from "@playwright/test";
import { jeton } from "./api";

export { expect } from "@playwright/test";
export type { APIRequestContext, Browser, Locator, Page, Route, TestInfo } from "@playwright/test";

/** Tenant de démonstration local : sujet « developpeur-local », administrateur complet par ses rôles (identite/demo.sql). */
const TENANT_DEMONSTRATION = "0f3c2b1a-0000-4000-8000-00000000d3a0";
const CLE_JETON = "vinafood.jeton-developpement";

/**
 * Chaque onglet s'ouvre avec la session de l'administratrice de démonstration, comme après un passage par /connexion (MT-02 ter) :
 * aucune page n'est accessible sans session. Une session déjà posée (opérateur de la plateforme, déconnexion) n'est pas remplacée.
 */
export const test = base.extend({
  page: async ({ page }, utiliser) => {
    await page.addInitScript(([cle, valeur]) => {
      if (sessionStorage.getItem(cle) === null) sessionStorage.setItem(cle, valeur);
    }, [CLE_JETON, jeton(TENANT_DEMONSTRATION)] as const);
    await utiliser(page);
  },
});
