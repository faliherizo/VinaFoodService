import { mkdirSync, writeFileSync } from "node:fs";
import type { FullResult, Reporter, TestCase, TestResult } from "@playwright/test/reporter";
import { EXIGENCES, INDEX_EXIGENCES } from "./donnees";

/**
 * Rapport de couverture par exigence (VF-37) : `rapport/exigences.md` (hors dépôt, `.gitignore`) liste chaque EF, ses scénarios
 * et leur résultat, et les écarts déclarés (ce qui n'est pas livré, et la story qui le reprend). Écrit seulement si un scénario
 * d'exigence a été joué : un tir ciblé sur une autre spec ne l'écrase pas.
 */
const SORTIE = new URL("../rapport/", import.meta.url);
const SYMBOLES: Readonly<Record<string, string>> = { passed: "réussi", failed: "échoué", timedOut: "délai dépassé", skipped: "non joué",
  interrupted: "interrompu" };

type Resultat = { readonly titre: string; readonly statut: string };

function cellule(texte: string): string {
  return texte.replace(/\|/g, "\\|").replace(/\n/g, " ");
}

export default class RapportExigences implements Reporter {
  private readonly resultats = new Map<string, Resultat[]>();

  onTestEnd(test: TestCase, result: TestResult): void {
    const exigence = test.annotations.find((annotation) => annotation.type === "exigence")?.description;
    if (exigence === undefined) return;
    const deja = this.resultats.get(exigence) ?? [];
    this.resultats.set(exigence, [...deja.filter((resultat) => resultat.titre !== test.title), { titre: test.title, statut: result.status }]);
  }

  onEnd(result: FullResult): void {
    if (this.resultats.size === 0) return;
    mkdirSync(SORTIE, { recursive: true });
    writeFileSync(new URL("exigences.md", SORTIE), this.rediger(result));
  }

  private scenarios(id: string): { readonly textes: readonly string[]; readonly valide: boolean } {
    const prevus = EXIGENCES.find((candidate) => candidate.id === id)?.scenarios ?? [];
    const joues = this.resultats.get(id) ?? [];
    const textes = prevus.map((scenario) => {
      const statut = joues.find((joue) => joue.titre === scenario.titre)?.statut ?? "skipped";
      return `${scenario.titre} — **${SYMBOLES[statut] ?? statut}**`;
    });
    const valide = prevus.length > 0 && prevus.every((scenario) => joues.some((joue) => joue.titre === scenario.titre && joue.statut === "passed"));
    return { textes, valide };
  }

  private ligne(id: string, libelle: string): string {
    const { textes, valide } = this.scenarios(id);
    const ecarts = (EXIGENCES.find((candidate) => candidate.id === id)?.ecarts ?? []).map((ecart) => `${ecart.description} (${ecart.story})`);
    const partielle = ecarts.length === 0 ? "Validée" : "Validée (partielle)";
    const scenarios = textes.length === 0 ? "aucun scénario" : textes.join("<br>");
    const colonneEcarts = ecarts.length === 0 ? "—" : ecarts.join("<br>");
    return `| ${id} | ${cellule(libelle)} | ${valide ? partielle : "Non validée"} | ${cellule(scenarios)} | ${cellule(colonneEcarts)} |`;
  }

  private rediger(result: FullResult): string {
    const lignes = INDEX_EXIGENCES.exigences.map((exigence) => this.ligne(exigence.id, exigence.libelle));
    const validees = lignes.filter((ligne) => ligne.includes("| Validée")).length;
    return [
      "# Couverture des exigences fonctionnelles par les scénarios e2e (VF-37)", "",
      `Tir du ${new Date().toISOString()} — statut global : ${result.status} — ${String(validees)} exigence(s) validée(s) sur ${String(lignes.length)}.`,
      "Une exigence n'est validée que si chacun de ses scénarios a réussi ; « partielle » signale des écarts déclarés.", "",
      "| Exigence | Libellé | État | Scénarios | Écarts (story de suite) |", "|---|---|---|---|---|", ...lignes, "",
    ].join("\n");
  }
}
