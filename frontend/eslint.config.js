import js from "@eslint/js";
import { defineConfig } from "eslint/config";
import boundaries from "eslint-plugin-boundaries";
import i18next from "eslint-plugin-i18next";
import { createTypeScriptImportResolver } from "eslint-import-resolver-typescript";
import importX from "eslint-plugin-import-x";
import jsxA11y from "eslint-plugin-jsx-a11y";
import reactHooks from "eslint-plugin-react-hooks";
import globals from "globals";
import tseslint from "typescript-eslint";
import vinafood from "./outils/eslint/regles-vinafood.js";

/** Un dossier = une responsabilité (ADR 0002, guide DDD/Clean/CQRS §5) : un type d'élément par dossier du catalogue. */
const PAR_MODULE = [
  ["domaine-modele", "domaine/modele"],
  ["domaine-regle", "domaine/regle"],
  ["domaine-erreur", "domaine/erreur"],
  ["application-port", "application/port"],
  ["application-cas-utilisation", "application/cas-utilisation"],
  ["application-cle", "application/cle"],
  ["infrastructure-http", "infrastructure/http"],
  ["infrastructure-dto", "infrastructure/dto"],
  ["infrastructure-mappeur", "infrastructure/mappeur"],
  ["ui-page", "ui/page"],
  ["ui-modale", "ui/modale"],
  ["ui-composant", "ui/composant"],
];

const TRANSVERSES = [
  ["infrastructure-authentification", "src/commun/infrastructure/authentification"],
  // Stockage persistant chiffré du navigateur (IndexedDB + WebCrypto), adaptateur de `StockageLocal` (VF-15, ADR 0153).
  ["infrastructure-stockage", "src/commun/infrastructure/stockage"],
  ["i18n-configuration", "src/commun/i18n/configuration"],
  ["i18n-ressources", "src/commun/i18n/ressources"],
  ["app-composition", "src/app/composition"],
  ["app-routes", "src/app/routes"],
  ["app-demarrage", "src/app/demarrage"],
  ["outillage-test", "src/test"],
];

const ELEMENTS = [
  ...PAR_MODULE.map(([type, dossier]) => ({ type, pattern: `src/*/${dossier}`, capture: ["module"], partialMatch: false })),
  ...TRANSVERSES.map(([type, dossier]) => ({ type, pattern: dossier, partialMatch: false })),
];

const DOMAINE = ["domaine-modele", "domaine-regle", "domaine-erreur"];
const UI = ["ui-page", "ui-modale", "ui-composant"];
const APPLICATION = ["application-port", "application-cas-utilisation", "application-cle"];

/** Même module que l'appelant, ou noyau `commun` : un module métier n'importe jamais un autre module métier. */
function memeModule(...types) {
  return types.flatMap((type) => [
    { element: { type, captured: { module: "{{ from.captured.module }}" } } },
    { element: { type, captured: { module: "commun" } } },
  ]);
}

function elements(...types) {
  return types.map((type) => ({ element: { type } }));
}

function autoriser(type, ...cibles) {
  return { from: { element: { type } }, allow: { to: cibles.flat() } };
}

function externes(types, ...sources) {
  return { from: { element: { types: { anyOf: types } } }, allow: { to: { module: { origin: "external", source: sources } } } };
}

/**
 * Dépendances (guide §6) : le domaine n'importe que le domaine ; l'UI n'importe jamais l'infrastructure ni les DTO ;
 * seule `app/composition` connaît les adaptateurs (inversion des dépendances, normes §2 D).
 */
const POLITIQUES = [
  externes(APPLICATION, "react", "@tanstack/react-query"),
  externes(UI, "react", "react-i18next", "react-router", "@tanstack/react-query"),
  externes(["i18n-configuration"], "i18next", "react-i18next"),
  { from: { element: { types: { anyOf: ["app-composition", "app-routes", "app-demarrage", "outillage-test"] } } },
    allow: { to: { module: { origin: ["external", "core"] } } } },
  { from: { file: { categories: "test" } }, allow: { to: { module: { origin: "external" } } } },
  autoriser("domaine-modele", memeModule("domaine-modele", "domaine-erreur")),
  autoriser("domaine-erreur", memeModule("domaine-erreur", "domaine-modele")),
  autoriser("domaine-regle", memeModule(...DOMAINE)),
  autoriser("application-port", memeModule(...DOMAINE, "application-port")),
  autoriser("application-cle", memeModule("domaine-modele")),
  autoriser("application-cas-utilisation", memeModule(...DOMAINE, "application-port", "application-cle",
    "application-cas-utilisation")),
  autoriser("infrastructure-dto", memeModule("infrastructure-dto")),
  autoriser("infrastructure-mappeur", memeModule(...DOMAINE, "infrastructure-dto", "infrastructure-mappeur")),
  autoriser("infrastructure-http", memeModule(...DOMAINE, "application-port", "infrastructure-dto", "infrastructure-mappeur",
    "infrastructure-http")),
  autoriser("infrastructure-authentification", memeModule(...DOMAINE, "application-port")),
  autoriser("infrastructure-stockage", { element: { type: "application-port", captured: { module: "commun" } } },
    elements("infrastructure-stockage")),
  autoriser("i18n-configuration", elements("i18n-configuration", "i18n-ressources")),
  autoriser("ui-composant", memeModule(...DOMAINE, "application-cas-utilisation", "ui-composant")),
  autoriser("ui-modale", memeModule(...DOMAINE, "application-cas-utilisation", "ui-composant", "ui-modale")),
  autoriser("ui-page", memeModule(...DOMAINE, "application-cas-utilisation", "ui-composant", "ui-modale")),
  autoriser("app-composition", elements(...DOMAINE, "application-port", "application-cas-utilisation", "infrastructure-http",
    "infrastructure-authentification", "infrastructure-stockage", "i18n-configuration", "app-routes", "app-composition")),
  autoriser("app-routes", elements(...DOMAINE, "ui-page", "ui-composant", "app-routes")),
  autoriser("app-demarrage", elements(...DOMAINE, "application-port", "application-cas-utilisation",
    "infrastructure-authentification", "i18n-configuration", "app-composition", "app-routes", "app-demarrage")),
  { from: { file: { categories: "test" } }, allow: { to: { element: { type: "outillage-test" } } } },
  { from: { element: { type: "outillage-test" } }, allow: { to: { element: { types: { anyOf: ELEMENTS.map((element) => element.type) } } } } },
];

export default defineConfig(
  { ignores: ["dist", "coverage", "reports", ".stryker-tmp", "node_modules"] },
  js.configs.recommended,
  ...tseslint.configs.strictTypeChecked,
  ...tseslint.configs.stylisticTypeChecked,
  {
    languageOptions: {
      ecmaVersion: 2023,
      globals: { ...globals.browser },
      parserOptions: { projectService: { allowDefaultProject: ["eslint.config.js"] }, tsconfigRootDir: import.meta.dirname },
    },
  },
  {
    files: ["src/**/*.{ts,tsx}"],
    plugins: { "react-hooks": reactHooks, "jsx-a11y": jsxA11y, boundaries, "import-x": importX, i18next, vinafood },
    settings: {
      "boundaries/elements": ELEMENTS,
      "boundaries/files": [{ category: "test", pattern: "**/*.test.{ts,tsx}" }],
      "boundaries/include": ["src/**/*"],
      "import/resolver": { typescript: { alwaysTryTypes: true } },
      "import-x/resolver-next": [createTypeScriptImportResolver({ alwaysTryTypes: true })],
    },
    rules: {
      ...reactHooks.configs.recommended.rules,
      ...jsxA11y.flatConfigs.strict.rules,
      "boundaries/dependencies": ["error", { default: "disallow", checkAllOrigins: true, policies: POLITIQUES }],
      "boundaries/no-unknown-files": "error",
      "boundaries/no-unknown-dependencies": "off",
      "vinafood/nommage": "error",
      "import-x/no-cycle": ["error", { ignoreExternal: true }],
      "i18next/no-literal-string": ["error", { mode: "jsx-only", "jsx-attributes": { include: ["aria-label", "title", "alt", "placeholder"] } }],
      "max-lines-per-function": ["error", { max: 40, skipBlankLines: true, skipComments: true }],
      "max-params": ["error", 4],
      complexity: ["error", 10],
      "max-depth": ["error", 3],
      "no-console": "error",
      eqeqeq: ["error", "always", { null: "ignore" }],
      "@typescript-eslint/consistent-type-imports": "error",
      "@typescript-eslint/no-floating-promises": "error",
      "@typescript-eslint/no-confusing-void-expression": ["error", { ignoreArrowShorthand: true }],
      "@typescript-eslint/restrict-template-expressions": ["error", { allowNumber: false }],
    },
  },
  {
    files: ["src/**/*.test.{ts,tsx}", "src/test/**"],
    rules: { "max-lines-per-function": "off", "i18next/no-literal-string": "off" },
  },
  {
    // Structure AAA bloquante (normes §6.2), suites de contrat partagées comprises.
    files: ["src/**/*.test.{ts,tsx}", "src/test/contrat*.ts"],
    plugins: { vinafood },
    rules: { "vinafood/structure-aaa": "error" },
  },
  {
    // Service worker (VF-15) : JavaScript servi tel quel, hors du projet TypeScript, dans la portée d'un service worker.
    files: ["public/**/*.js"],
    extends: [tseslint.configs.disableTypeChecked],
    languageOptions: { globals: { ...globals.serviceworker } },
  },
  {
    files: ["eslint.config.js", "outils/**/*.js"],
    extends: [tseslint.configs.disableTypeChecked],
    languageOptions: { globals: { ...globals.node } },
  },
);
