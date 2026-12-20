import { test as base, type Browser, type Page, type TestInfo } from "@playwright/test";
import { jeton } from "./api";

export { expect } from "@playwright/test";
export type { APIRequestContext, Browser, Locator, Page, Route, TestInfo } from "@playwright/test";

/** Tenant de démonstration local : sujet « developpeur-local », administrateur complet par ses rôles (identite/demo.sql). */
const TENANT_DEMONSTRATION = "0f3c2b1a-0000-4000-8000-00000000d3a0";
const CLE_JETON = "vinafood.jeton-developpement";
/** Marque de l'onglet d'un visiteur : sa session initiale n'est posée qu'au premier chargement. */
const MARQUE_VISITEUR = "e2e.visiteur";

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

/**
 * Onglet d'un visiteur dans un contexte neuf, mêmes adresse et largeur que le projet en cours. Au premier chargement seulement, la
 * session de l'onglet reçoit `jetonInitial` ; vide par défaut, il marque une session fermée, que le jeton initial du client de
 * développement (`VITE_JETON_DEVELOPPEMENT`) ne rouvre pas : le visiteur est sans session quel que soit le client visé (Vite ou
 * conteneur de démonstration), et la connexion choisie ensuite ouvre bien la session de l'onglet.
 */
export async function visiteur(navigateur: Browser, info: TestInfo, jetonInitial = ""): Promise<Page> {
  const { baseURL, viewport } = info.project.use;
  const contexte = await navigateur.newContext({ ...(baseURL === undefined ? {} : { baseURL }), ...(viewport === undefined ? {} : { viewport }) });
  const page = await contexte.newPage();
  await page.addInitScript(([cle, marque, jeton]) => {
    if (sessionStorage.getItem(marque) !== null) return;
    sessionStorage.setItem(marque, "1");
    sessionStorage.setItem(cle, jeton);
  }, [CLE_JETON, MARQUE_VISITEUR, jetonInitial] as const);
  return page;
}
