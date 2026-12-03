import { expect, type Locator, type Page } from "./session";

/**
 * Indicateur de chargement (« Chargement… », `role="status"`). On n'attend que lui : une région d'annonce permanente et vide
 * (confirmations annoncées sans voler le focus, WCAG 4.1.3) est présente dès l'affichage de certains écrans et ne signifie
 * pas qu'un chargement est en cours.
 */
const CHARGEMENT = /^(Chargement…|…)$/;

/**
 * Restreint une liste référentielle (filtrée et paginée par dix) à l'élément cherché : le champ de filtre n'existe qu'au-delà
 * d'une page, d'où l'attente de la fin du chargement avant de savoir s'il faut l'utiliser.
 */
export async function filtrerListe(page: Page, texte: string): Promise<void> {
  // Une modale <dialog> ouverte rend la page inerte : le champ de filtre n'y serait pas trouvé.
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByRole("status").filter({ hasText: CHARGEMENT })).toHaveCount(0);
  const filtre = page.getByRole("searchbox", { name: "Filtrer la liste" });
  if (await filtre.count() > 0) await filtre.fill(texte);
}

/** Parcourt une liste paginée par l'API (dix par page) jusqu'à l'élément cherché, que des tirs parallèles ont pu repousser. */
export async function allerJusqua(zone: Locator, element: Locator): Promise<void> {
  await expect(zone.page().getByRole("dialog")).toHaveCount(0);
  await expect(zone.getByRole("status").filter({ hasText: CHARGEMENT })).toHaveCount(0);
  const suivante = zone.getByRole("button", { name: "Page suivante" });
  const position = zone.getByText(/^Page \d+ sur \d+$/);
  while (await element.count() === 0 && await suivante.isEnabled()) {
    const avant = await position.textContent();
    await suivante.click();
    await expect(position).not.toHaveText(avant ?? "");
  }
}
