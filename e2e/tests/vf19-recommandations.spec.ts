import type { Locator, Page } from "@playwright/test";
import { expect, test, type APIRequestContext, type TestInfo } from "../src/session";
import { ADRESSE_API, jeton } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF19 } from "../src/donnees";

const { cycleIngredients: CYCLE } = VF19;
const CYCLES = `${ADRESSE_API}/api/v1/menu/cycles`;
const autorisation = () => ({ Authorization: `Bearer ${jeton(CYCLE.tenant)}` });

function cheminPropositions(strategie: string, cycle: string = VF19.cycleId): string {
  return `${VF19.chemin}?cycle=${cycle}&strategie=${strategie}`;
}

/** Cycle de la spec déjà créé sur le camp (rejeu sur la même base), cherché par son nom page par page. */
async function cycleExistant(request: APIRequestContext, nom: string): Promise<string | undefined> {
  for (let page = 1; ; page += 1) {
    const reponse = await request.get(`${CYCLES}?siteId=${CYCLE.siteId}&page=${String(page)}&taille=100`, { headers: autorisation() });
    expect(reponse.status()).toBe(200);
    const lus = (await reponse.json()) as { elements: { id: string; nom: string }[]; totalPages: number };
    const trouve = lus.elements.find((cycle) => cycle.nom === nom);
    if (trouve !== undefined) return trouve.id;
    if (page >= lus.totalPages) return undefined;
  }
}

/** Cycle de la spec créé par l'API (Arrange), puis ses repas posés un à un sous la version lue (If-Match, ADR 0040). */
async function creerCycle(request: APIRequestContext, nom: string): Promise<string> {
  const creation = await request.post(CYCLES, { headers: autorisation(),
    data: { siteId: CYCLE.siteId, nom, dureeJours: CYCLE.dureeJours, debut: CYCLE.debut } });
  expect(creation.status(), await creation.text()).toBe(201);
  const { id } = (await creation.json()) as { id: string };
  let version = (await request.get(`${CYCLES}/${id}`, { headers: autorisation() })).headers()["etag"] ?? "";
  for (const repas of CYCLE.repas) {
    const pose = await request.put(`${CYCLES}/${id}/repas`, { headers: { ...autorisation(), "If-Match": version }, data: repas });
    expect(pose.status(), await pose.text()).toBe(204);
    version = pose.headers()["etag"] ?? "";
  }
  return id;
}

/**
 * Cycle « ingrédients communs » propre à ce test et à cette largeur : retrouvé, ou créé au premier tir sur la base. Un nom par test
 * et par largeur, car les tests tournent en parallèle : aucun ne lit le cycle d'un autre avant que ses repas soient posés.
 */
async function cycleIngredients(request: APIRequestContext, info: TestInfo): Promise<string> {
  const nom = `${CYCLE.nom} — ${info.project.name} — ${info.title.slice(0, 24)}`;
  return (await cycleExistant(request, nom)) ?? creerCycle(request, nom);
}

/** Première carte de proposition : section titrée « Jour n (date), repas : … ». */
function premiereProposition(page: Page): Locator {
  return page.getByRole("region", { name: VF19.titreSection })
    .getByRole("region", { name: new RegExp(`^${VF19.debutProposition}\\d+`) }).first();
}

/**
 * VF-19 — recommandations expliquées (EF-26, EF-48, EF-49, ADR 0104) : la carte des propositions, la modale de refus (erreur de
 * champ affichée) et la colonne « Réemploi proposé » du registre des surplus sont contrôlées (axe-core, débordement, cibles ≥ 44 px,
 * superposition) à chaque largeur de référence. Rien n'est décidé : les cycles restent intacts d'un tir à l'autre.
 */
test.describe("VF-19 — recommandations expliquées", () => {
  test("le choix du cycle place la demande dans l'adresse (EF-26)", async ({ page }) => {
    // Arrange
    await page.goto(VF19.chemin);
    await page.getByLabel(VF19.champCycle, { exact: true }).selectOption(VF19.cycleId);

    // Act
    await page.getByRole("button", { name: VF19.afficher }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`cycle=${VF19.cycleId}`));
    await expect(page.getByLabel(VF19.champCycle, { exact: true }).locator("option:checked")).toContainText(VF19.cycle);
  });

  test("chaque proposition publie ce qui change et ses facteurs, avec « Accepter » et « Refuser » nommés (EF-49, ADR 0104)",
    async ({ page, request }, info) => {
      // Arrange
      const cycle = await cycleIngredients(request, info);

      // Act
      await page.goto(cheminPropositions(VF19.strategie, cycle));

      // Assert
      const carte = premiereProposition(page);
      await expect(carte.getByRole("heading", { name: VF19.facteurs, exact: true })).toBeVisible();
      await expect(carte.getByRole("listitem").first()).toBeVisible();
      await expect(carte.getByRole("button", { name: new RegExp(`^${VF19.refuser}${VF19.debutProposition}`) })).toBeVisible();
      await expect(page.getByRole("region", { name: VF19.decisions })).toBeVisible();
      await verifierConformite(page);
      await verifierSansSuperposition(page, "main");
    });

  test("la modale de refus exige un motif et reste conforme, erreur affichée (ADR 0104)", async ({ page, request }, info) => {
    // Arrange
    await page.goto(cheminPropositions(VF19.strategie, await cycleIngredients(request, info)));
    await premiereProposition(page).getByRole("button", { name: new RegExp(`^${VF19.refuser}`) }).click();
    const modale = page.getByRole("dialog", { name: new RegExp(`^${VF19.refuser}`) });

    // Act
    await modale.getByRole("button", { name: VF19.refuserProposition }).click();

    // Assert
    await expect(modale.getByText(VF19.motifRequis)).toBeVisible();
    await expect(modale.getByLabel(VF19.motif)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le réemploi des surplus est proposé ou expliqué, et reste conforme (EF-48)", async ({ page }) => {
    // Act
    await page.goto(cheminPropositions(VF19.strategieReemploi));

    // Assert
    await expect(page.getByRole("region", { name: VF19.titreSection }).getByRole("region", { name: VF19.decisions })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le registre des surplus lit le réemploi proposé par le menu (EF-48)", async ({ page }) => {
    // Act
    await page.goto(VF19.cheminSurplus);

    // Assert
    const tableau = page.getByRole("table", { name: VF19.surplusDisponibles });
    await expect(tableau.getByRole("row").nth(1).getByRole("cell").last()).toHaveText(new RegExp(VF19.reemploi));
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
