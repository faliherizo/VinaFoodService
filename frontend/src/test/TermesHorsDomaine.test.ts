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

/** Entrées qui portent un terme du domaine de la santé, hors exceptions motivées : « clé — terme ». */
function vestiges(ressource: unknown): string[] {
  return aplatir(ressource).filter((entree) => !(entree.cle in EXCEPTIONS)).flatMap((entree) => TERMES
    .filter((terme) => terme.test(entree.cle) || terme.test(entree.texte)).map((terme) => `${entree.cle} — ${terme.source}`));
}

/**
 * VF-54 : le socle vient d'un produit de santé (ADR 0100) ; ses libellés ne doivent pas réapparaître dans VinaFoodService. La liste
 * des termes est une donnée (termesHorsDomaine.json) ; une exception y nomme la clé et son motif.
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
