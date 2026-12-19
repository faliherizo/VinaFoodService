import react from "@vitejs/plugin-react";
import { defineConfig, loadEnv } from "vite";

// Ports choisis pour ne pas entrer en conflit avec les autres projets du poste (5180 et 8090 déjà pris).
const PORT_CLIENT = 5191;
const ADRESSE_API = "http://localhost:8121";

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const cibleApi = env["API_PROXY_TARGET"] ?? ADRESSE_API;
  return {
    plugins: [react()],
    server: { host: "0.0.0.0", port: PORT_CLIENT, strictPort: true, proxy: { "/api": { target: cibleApi }, "/scim": { target: cibleApi }, "/oidc": { target: process.env["OIDC_PROXY_TARGET"] ?? "http://localhost:8125" } } },
    test: {
      environment: "jsdom",
      setupFiles: ["src/test/preparation.ts"],
      include: ["src/**/*.test.{ts,tsx}"],
      restoreMocks: true,
      testTimeout: 30000,
      coverage: {
        provider: "v8",
        include: ["src/**/*.{ts,tsx}"],
        exclude: [
          "src/**/*.test.{ts,tsx}",
          // Point d'entrée : monte l'application dans le DOM réel, exercé par les tests E2E Playwright.
          "src/app/demarrage/main.tsx",
          // Déclarations de types globales (aucune instruction exécutable).
          "src/app/demarrage/vite-env.d.ts",
          // Outillage de test, nommé fichier par fichier : il n'est pas livré en production.
          "src/test/preparation.ts",
          "src/test/rendu.tsx",
          "src/test/accessibilite.ts",
          "src/test/PatientMemoire.ts",
          "src/test/TypesIdentifiantMemoire.ts",
          "src/test/OrganisationMemoire.ts",
          "src/test/PartenaireMemoire.ts",
          "src/test/CataloguesMemoire.ts",
          "src/test/AccesMemoire.ts",
          "src/test/PrevisionMemoire.ts",
          "src/test/MenuMemoire.ts",
          "src/test/ApprovisionnementMemoire.ts",
          "src/test/donneesApprovisionnement.ts",
          "src/test/CatalogueMemoire.ts",
          "src/test/donneesCatalogue.ts",
          "src/test/TarificationMemoire.ts",
          "src/test/RecetteMemoire.ts",
          "src/test/ProductionMemoire.ts",
          "src/test/PilotageMemoire.ts",
          "src/test/InventaireMemoire.ts",
          "src/test/RepriseMemoire.ts",
          "src/test/EchangesMemoire.ts",
          "src/test/ConnecteurFinancierMemoire.ts",
          "src/test/TraiteurMemoire.ts",
          "src/test/FinanceMemoire.ts",
          "src/test/donneesFinance.ts",
          "src/test/ControlePrixMemoire.ts",
          "src/test/donneesControlePrix.ts",
          "src/test/BudgetsMemoire.ts",
          "src/test/donneesBudgets.ts",
          "src/test/ClientHttpFactice.ts",
          "src/test/contratPatientGateway.ts",
          "src/test/contratStockageLocal.ts",
          "src/test/SynchronisationMemoire.ts",
          "src/test/StockageMemoire.ts",
          "src/test/ReseauFactice.ts",
          "src/test/IndexedDbFactice.ts",
          "src/test/donneesSynchronisation.ts",
          "src/test/fileSynchronisation.ts",
        ],
        reporter: ["text-summary", "text", "json-summary"],
        // Portes bloquantes : agrégé ET chaque fichier pris isolément (normes §6.3).
        thresholds: { lines: 96, statements: 96, functions: 96, branches: 92, perFile: true },
      },
    },
  };
});
