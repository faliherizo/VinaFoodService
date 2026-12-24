import { existsSync, readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import enCA from "../commun/i18n/ressources/en-CA.json";
import frCA from "../commun/i18n/ressources/fr-CA.json";
import garde from "./termesHorsDomaine.json";

/** Une entrée de ressource : clé complète (« a.b.c ») et texte (une liste est lue élément par élément). */
interface Entree { readonly cle: string; readonly texte: string }

function aplatir(objet: unknown, prefixe = ""): Entree[] {
  if (typeof objet === "string") return [{ cle: prefixe, texte: objet }];
  if (Array.isArray(objet)) return objet.flatMap((element) => aplatir(element, prefixe));
  if (objet === null || typeof objet !== "object") return [];
  return Object.entries(objet).flatMap(([cle, valeur]) => aplatir(valeur, prefixe === "" ? cle : `${prefixe}.${cle}`));
}

const TERMES = garde.termes.map((terme) => new RegExp(terme, "iu"));
const EXCEPTIONS: Readonly<Record<string, string>> = garde.exceptions;
const TERMES_ESSAIS = garde.termesEssais.map((terme) => new RegExp(terme, "iu"));
const EXCEPTIONS_ESSAIS: Readonly<Record<string, string>> = garde.exceptionsEssais;

/** Entrées qui portent un terme du domaine de la santé, hors exceptions motivées : « clé — terme ». */
function vestiges(ressource: unknown): string[] {
  return aplatir(ressource).filter((entree) => !(entree.cle in EXCEPTIONS)).flatMap((entree) => TERMES
    .filter((terme) => terme.test(entree.cle) || terme.test(entree.texte)).map((terme) => `${entree.cle} — ${terme.source}`));
}

/** Un essai du client : un fichier `*.test.ts` ou `*.test.tsx`, ou un fichier du dossier des doublures `src/test`. */
function estUnEssai(chemin: string): boolean {
  return /\.test\.tsx?$/u.test(chemin) || (chemin.startsWith("src/test/") && /\.[a-z]+$/u.test(chemin));
}

/** Contenu des fichiers de `src`, par chemin relatif au dossier du client. */
function lireLesSources(dossier: string): Record<string, string> {
  const chemins = readdirSync(join(dossier, "src"), { recursive: true, encoding: "utf-8" })
    .map((chemin) => `src/${chemin.replaceAll("\\", "/")}`).filter(estUnEssai);
  return Object.fromEntries(chemins.map((chemin) => [chemin, readFileSync(join(dossier, chemin), "utf-8")]));
}

/** Lignes des essais qui portent un terme refusé, hors fichiers admis : « chemin:ligne — terme ». */
function vestigesDesEssais(fichiers: Readonly<Record<string, string>>, admis: Readonly<Record<string, string>>): string[] {
  return Object.keys(fichiers).filter((chemin) => estUnEssai(chemin) && !(chemin in admis)).sort()
    .flatMap((chemin) => (fichiers[chemin] ?? "").split("\n").flatMap((ligne, rang) => TERMES_ESSAIS
      .filter((terme) => terme.test(ligne)).map((terme) => `${chemin}:${String(rang + 1)} — ${terme.source}`)));
}

/** Fichiers admis absents du dossier du client ou sans motif. */
function fichiersAdmisOrphelins(dossier: string, admis: Readonly<Record<string, string>>): string[] {
  return Object.entries(admis).filter(([chemin, motif]) => !existsSync(join(dossier, chemin)) || motif.trim().length === 0)
    .map(([chemin]) => chemin);
}

/**
 * VF-54 : le socle vient d'un produit de santé (ADR 0100) ; ses libellés ne doivent pas réapparaître dans VinaFoodService. La liste
 * des termes est une donnée (termesHorsDomaine.json) ; une exception y nomme la clé et son motif. VF-86 : ses données d'essai non plus.
 */
describe("ressources de traduction sans vestige du domaine de la santé", () => {
  it.each([["fr-CA", frCA], ["en-CA", enCA]] as const)("%s ne porte aucun terme du domaine de la santé", (_langue, ressource) => {
    // Act
    const trouves = vestiges(ressource);

    // Assert
    expect(trouves).toEqual([]);
  });

  it("signale un terme du domaine de la santé, dans la clé comme dans le texte d'une liste", () => {
    // Arrange
    const ressource = { aide: { patients: { titre: "Recherche" }, cycles: { notions: ["Message HL7 reçu"] } }, menu: { titre: "Menus" } };

    // Act
    const trouves = vestiges(ressource);

    // Assert
    expect(trouves).toEqual(["aide.patients.titre — patient", "aide.cycles.notions — hl7"]);
  });

  it("chaque exception est motivée et vise une clé qui existe encore", () => {
    // Arrange
    const cles = new Set([...aplatir(frCA), ...aplatir(enCA)].map((entree) => entree.cle));

    // Act
    const orphelines = Object.entries(EXCEPTIONS).filter(([cle, motif]) => !cles.has(cle) || motif.trim().length === 0);

    // Assert
    expect(orphelines).toEqual([]);
  });
});

describe("essais du client sans vestige du domaine de la santé (VF-86)", () => {
  it("aucun essai ni aucune doublure ne porte un terme du domaine de la santé", () => {
    // Arrange
    const fichiers = lireLesSources(process.cwd());

    // Act
    const trouves = vestigesDesEssais(fichiers, EXCEPTIONS_ESSAIS);

    // Assert
    expect(Object.keys(fichiers).length).toBeGreaterThan(100);
    expect(trouves).toEqual([]);
  });

  it("signale un vestige ligne à ligne, hors des fichiers admis et des sources qui ne sont pas des essais", () => {
    // Arrange
    const fichiers = {
      "src/a/Catalogue.test.ts": "catalogue(\"allergene\");\ncatalogue(\"Pathogene\", \"SIL-P\");\n",
      "src/a/Admis.test.ts": "role(\"approbation-depistage\");\n",
      "src/a/Ecran.tsx": "Hôpital de Hull\n",
      "src/test/Doublure.ts": "const BON = \"Hopital-2026\";\nrecepteurs.patienter();\nnettoyer(\"désinfection\", \"toxi-infection alimentaire\");\n",
    };

    // Act
    const trouves = vestigesDesEssais(fichiers, { "src/a/Admis.test.ts": "Échantillon admis" });

    // Assert
    expect(trouves).toEqual(["src/a/Catalogue.test.ts:2 — pathog[eè]ne", "src/a/Catalogue.test.ts:2 — \\bSIL-P\\b",
      "src/test/Doublure.ts:1 — h[ôo]pital"]);
  });

  it("chaque fichier admis est motivé et existe encore", () => {
    // Act
    const orphelins = fichiersAdmisOrphelins(process.cwd(), EXCEPTIONS_ESSAIS);

    // Assert
    expect(orphelins).toEqual([]);
  });
});
