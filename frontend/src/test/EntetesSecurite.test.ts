import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, it } from "vitest";

/** Le serveur de développement n'envoie pas ces en-têtes : une politique trop stricte ne casse que la version déployée. */
const entetes = readFileSync(resolve(process.cwd(), "docker/nginx/vinafood-en-tetes-securite.conf"), "utf-8");
const politique = /Content-Security-Policy "([^"]+)"/.exec(entetes)?.[1] ?? "";
const sources = (directive: string) => politique.split(";").map((partie) => partie.trim().split(" ")).find(([nom]) => nom === directive)?.slice(1);

describe("politique de sécurité du contenu servie en exploitation", () => {
  it("laisse afficher les photos lues avec le jeton (adresses d'objet), et aucune image d'un autre site", () => {
    // Act
    const images = sources("img-src");

    // Assert
    expect(images).toEqual(["'self'", "data:", "blob:"]);
  });

  it("n'admet des scripts que de l'application", () => {
    // Act
    const scripts = sources("script-src");

    // Assert
    expect(scripts).toEqual(["'self'"]);
  });
});
