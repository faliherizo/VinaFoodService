import { defineConfig, devices } from "@playwright/test";

/**
 * Quatre largeurs de référence (normes §7). Par défaut la pile démarre seule : PostgreSQL (docker compose), API en profil
 * « local » sur le port 8122 (réservé aux E2E, 8121 étant l'API de mesure), client Vite (5191) muni d'un jeton de développement.
 * Avec `VINAFOOD_E2E_API` et `VINAFOOD_E2E_CLIENT` (service « e2e » de docker-compose.yml), la pile conteneurisée est visée telle quelle.
 */
const LARGEURS = [390, 768, 1280, 1680];
/**
 * Scénarios par exigence et porte de complétude (VF-37) : joués à la seule largeur de 1280 px ; la mise en page aux quatre largeurs
 * revient à ecrans.spec.ts et aux specs de story, et rejouer les écritures métier à chaque largeur multiplierait les données créées.
 */
const LARGEUR_DES_EXIGENCES = 1280;
const EXIGENCES = /exigences(-completude)?\.spec\.ts$/;
const ECRANS = /ecrans\.spec\.ts$/;
const API = "http://localhost:8122";
const CLIENT = process.env["VINAFOOD_E2E_CLIENT"] ?? "http://localhost:5191";
const PILE_FOURNIE = process.env["VINAFOOD_E2E_API"] !== undefined && process.env["VINAFOOD_E2E_CLIENT"] !== undefined;
/**
 * La pile conteneurisée répond en HTTP sous un nom d'hôte : le navigateur y refuse `crypto.subtle` et le service worker, dont le mode
 * hors ligne a besoin (ADR 0153). En exploitation, le client est servi en HTTPS ; ici, l'origine est déclarée sûre au navigateur
 * (canal « chromium » : la version allégée, prise par défaut sans fenêtre, ignore cette option).
 */
const ORIGINE = new URL(CLIENT);
const ORIGINE_A_DECLARER = ORIGINE.protocol === "http:" && ORIGINE.hostname !== "localhost" && ORIGINE.hostname !== "127.0.0.1";
const NAVIGATEUR = ORIGINE_A_DECLARER ? { channel: "chromium", launchOptions: { args: [`--unsafely-treat-insecure-origin-as-secure=${ORIGINE.origin}`] } } : {};
/**
 * Suites lancées séparément (ADR 0166), choisies par `VINAFOOD_E2E_SUITE` : « ecrans » (accessibilité et géométrie de chaque
 * écran), « parcours » (specs des stories) ou « exigences » (scénarios par exigence fonctionnelle et porte de complétude, VF-37).
 * Sans valeur, toutes ; une valeur inconnue arrête le tir plutôt que de tout jouer.
 */
const SUITES: Readonly<Record<string, { testMatch?: RegExp; testIgnore?: readonly RegExp[] }>> = {
  ecrans: { testMatch: ECRANS },
  parcours: { testIgnore: [ECRANS, EXIGENCES] },
  exigences: { testMatch: EXIGENCES },
};
const NOM_SUITE = process.env["VINAFOOD_E2E_SUITE"];
const SUITE = NOM_SUITE === undefined ? {} : SUITES[NOM_SUITE];
if (SUITE === undefined) {
  throw new Error(`VINAFOOD_E2E_SUITE inconnue : ${String(NOM_SUITE)} (attendu : ${Object.keys(SUITES).join(", ")})`);
}

export default defineConfig({
  testDir: "tests",
  ...(SUITE.testMatch === undefined ? {} : { testMatch: SUITE.testMatch }),
  fullyParallel: true,
  reporter: [["list"], ["html", { outputFolder: "rapport/html", open: "never" }], ["./src/rapport-exigences.ts"]],
  use: { baseURL: CLIENT, trace: "retain-on-failure", ...NAVIGATEUR },
  projects: LARGEURS.map((largeur) => ({
    name: `largeur-${String(largeur)}`,
    use: { ...devices["Desktop Chrome"], viewport: { width: largeur, height: 900 } },
    // Le testIgnore d'un projet remplace celui de la configuration : la suite et la largeur s'y combinent donc ici.
    testIgnore: [...(SUITE.testIgnore ?? []), ...(largeur === LARGEUR_DES_EXIGENCES ? [] : [EXIGENCES])],
  })),
  webServer: PILE_FOURNIE ? [] : [
    {
      command: "docker compose -f ../docker-compose.yml up -d --wait postgres && cd ../backend && ./mvnw -q spring-boot:run "
        + "-Dspring-boot.run.profiles=local -Dspring-boot.run.arguments=--server.port=8122",
      url: `${API}/actuator/health`,
      timeout: 240_000,
      reuseExistingServer: true,
    },
    {
      // Variables passées dans la commande : l'option « env » remplacerait tout l'environnement (PATH compris).
      command: `cd ../frontend && API_PROXY_TARGET=${API} VITE_JETON_DEVELOPPEMENT=$(../backend/outils/jeton-dev.sh) npm run dev`,
      url: "http://localhost:5191",
      timeout: 120_000,
      reuseExistingServer: true,
    },
  ],
});
