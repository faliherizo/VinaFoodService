import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, it } from "vitest";

/** Lue sur le disque, depuis le dossier du client : sous Vitest, l'import `?raw` d'une feuille CSS rend une chaîne vide. */
const feuille = readFileSync(resolve(process.cwd(), "src/app/demarrage/styles.css"), "utf-8");

/**
 * Une accolade oubliée ne casse pas la feuille : le navigateur referme le bloc à la fin du fichier. Toutes les règles qui suivent
 * passent alors, en silence, dans le bloc ouvert. Un `@media (max-width: 36rem)` resté ouvert a ainsi réservé aux téléphones tout
 * ce qui avait été écrit après lui (cellules du contrôle des prix superposées à partir de 768 px).
 */
function profondeurs(css: string): number[] {
  const sansCommentaires = css.replace(/\/\*[\s\S]*?\*\//g, "").replace(/"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'/g, "\"\"");
  const suite: number[] = [];
  let profondeur = 0;
  for (const caractere of sansCommentaires) {
    if (caractere === "{") profondeur += 1;
    if (caractere === "}") profondeur -= 1;
    suite.push(profondeur);
  }
  return suite;
}

describe("feuille de styles de l'application", () => {
  it("referme chaque bloc qu'elle ouvre, sans jamais fermer plus qu'elle n'a ouvert", () => {
    // Act
    const suite = profondeurs(feuille);

    // Assert
    expect(suite.every((profondeur) => profondeur >= 0)).toBe(true);
    expect(suite.at(-1)).toBe(0);
  });

  it("détecte un bloc resté ouvert", () => {
    // Arrange
    const css = "@media (max-width: 36rem) {\n  .a { color: red; }\n\n.b { display: block; }\n";

    // Act
    const suite = profondeurs(css);

    // Assert
    expect(suite.at(-1)).toBe(1);
  });

  it("ignore les accolades écrites dans un commentaire ou une chaîne", () => {
    // Arrange
    const css = "/* { */ .a::before { content: \"}\"; }";

    // Act
    const suite = profondeurs(css);

    // Assert
    expect(suite.at(-1)).toBe(0);
  });
});
