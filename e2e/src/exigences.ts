import { readFileSync } from "node:fs";
import { ADRESSE_API, valeurUnique } from "./api";
import { verifierConformite } from "./conformite";
import { ECRANS, GABARIT, INDEX_EXIGENCES, POPULATION_ADMINISTRATEUR, type AppelApi, type Etape, type Scenario,
  type VerificationCorps } from "./donnees";
import { jetonPopulation } from "./populations";
import type { APIResponse } from "@playwright/test";
import { expect, type APIRequestContext, type Page } from "./session";

/**
 * Exécuteur des scénarios par exigence (VF-37, ADR 0165) : interprète les étapes des fichiers `donnees/exigences/EF-xx.json`.
 * Chaque état d'écran observé passe le contrôle de conformité (axe-core WCAG 2.2 AA, débordement, cibles de 44 px).
 */
const FUSEAU = process.env["VINAFOOD_E2E_FUSEAU"] ?? "America/Toronto";
const CLE_JETON = "vinafood.jeton-developpement";
const JOUR_MS = 24 * 3600 * 1000;
const DELAI_REPETITION = 30_000;
const CHARGEMENT = /^(Chargement…|…)$/;

type Valeurs = Map<string, unknown>;

/** Date AAAA-MM-JJ du jour dans le fuseau de la plateforme, décalée de `jours`. */
function jourDecale(jours: number): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: FUSEAU, year: "numeric", month: "2-digit", day: "2-digit" })
    .format(new Date(Date.now() + jours * JOUR_MS));
}

function lundiDecale(semaines: number): string {
  const jour = new Date(`${jourDecale(0)}T12:00:00Z`);
  const recul = (jour.getUTCDay() + 6) % 7;
  return new Date(jour.getTime() + (semaines * 7 - recul) * JOUR_MS).toISOString().slice(0, 10);
}

/** Semaine ISO 8601 (AAAA-Wnn) du lundi décalé. */
function semaineIso(semaines: number): string {
  const jeudi = new Date(new Date(`${lundiDecale(semaines)}T12:00:00Z`).getTime() + 3 * JOUR_MS);
  const debutAnnee = Date.UTC(jeudi.getUTCFullYear(), 0, 1);
  const numero = Math.floor((jeudi.getTime() - debutAnnee) / (7 * JOUR_MS)) + 1;
  return `${String(jeudi.getUTCFullYear())}-W${String(numero).padStart(2, "0")}`;
}

function moisDecale(mois: number): string {
  const [annee, rang] = jourDecale(0).split("-").map(Number);
  const total = (annee ?? 0) * 12 + (rang ?? 1) - 1 + mois;
  return `${String(Math.floor(total / 12))}-${String(total % 12 + 1).padStart(2, "0")}`;
}

/** Valeur d'une date calculée (`aujourdhui`, `annee`, `jour+N`, `lundi-N`, `semaine+N`, `mois+N`). */
export function dateCalculee(nom: string): string {
  if (nom === "aujourdhui") return jourDecale(0);
  if (nom === "annee") return jourDecale(0).slice(0, 4);
  const [, genre = "", decalage = "0"] = /^(\w+?)([+-]\d+)$/.exec(nom) ?? [];
  const calculs: Readonly<Record<string, (n: number) => string>> = { jour: jourDecale, lundi: lundiDecale, semaine: semaineIso,
    mois: moisDecale };
  const calcul = calculs[genre];
  if (calcul === undefined) throw new Error(`Date calculée inconnue : {${nom}}`);
  return calcul(Number(decalage));
}

function valeurDe(nom: string, valeurs: Valeurs): unknown {
  if (valeurs.has(nom)) return valeurs.get(nom);
  return dateCalculee(nom);
}

/** Remplace les gabarits « {nom} » ; un texte qui n'est qu'un gabarit garde le type de la valeur (nombre, objet). */
export function remplir(valeur: unknown, valeurs: Valeurs): unknown {
  if (typeof valeur === "string") {
    const seul = /^\{([A-Za-z][\w+-]*)\}$/.exec(valeur);
    if (seul?.[1] !== undefined) return valeurDe(seul[1], valeurs);
    return valeur.replace(GABARIT, (_tout, nom: string) => String(valeurDe(nom, valeurs)));
  }
  if (Array.isArray(valeur)) return valeur.map((element: unknown) => remplir(element, valeurs));
  if (typeof valeur === "object" && valeur !== null) {
    return Object.fromEntries(Object.entries(valeur).map(([cle, element]) => [cle, remplir(element, valeurs)]));
  }
  return valeur;
}

const texteRempli = (texte: string, valeurs: Valeurs) => String(remplir(texte, valeurs));

/** Segment de chemin : `cle`, `cle[3]` ou `cle[champ=valeur]` (premier élément dont le champ vaut la valeur). */
function segment(courant: unknown, morceau: string): unknown {
  const [, cle = "", selecteur] = /^([^[]*)(?:\[(.+)\])?$/.exec(morceau) ?? [];
  const objetCourant = cle === "" ? courant : (courant as Record<string, unknown> | undefined)?.[cle];
  if (selecteur === undefined) return objetCourant;
  if (!Array.isArray(objetCourant)) return undefined;
  if (/^\d+$/.test(selecteur)) return (objetCourant as unknown[])[Number(selecteur)];
  const [champ = "", attendu = ""] = selecteur.split("=");
  return (objetCourant as Record<string, unknown>[]).find((element) => String(element[champ]) === attendu);
}

/** Valeur désignée par un chemin (`elements[code=X].prix`) ; "" désigne la racine. */
export function extraire(corps: unknown, chemin: string): unknown {
  if (chemin === "") return corps;
  return chemin.split(/\.(?![^[]*\])/).reduce<unknown>((courant, morceau) => segment(courant, morceau), corps);
}

const estNombre = (valeur: unknown) => valeur !== null && valeur !== "" && !Number.isNaN(Number(valeur)) && typeof valeur !== "object";

/** Égalité tolérante aux nombres sérialisés en texte (BigDecimal) : 12.5 et "12.50" sont égaux. */
function egal(lue: unknown, attendue: unknown): boolean {
  if (estNombre(lue) && estNombre(attendue) && (typeof lue === "number" || typeof attendue === "number")) return Number(lue) === Number(attendue);
  if (typeof attendue === "object" && attendue !== null) return contientPartiel(lue, attendue);
  return lue === attendue || (estNombre(lue) && estNombre(attendue) && Number(lue) === Number(attendue));
}

function contientPartiel(lue: unknown, attendue: object): boolean {
  if (Array.isArray(attendue)) return Array.isArray(lue) && attendue.every((element: unknown) => lue.some((candidat) => egal(candidat, element)));
  if (typeof lue !== "object" || lue === null) return false;
  return Object.entries(attendue).every(([cle, valeur]) => egal((lue as Record<string, unknown>)[cle], valeur));
}

function contient(lue: unknown, attendue: unknown): boolean {
  if (Array.isArray(lue)) return lue.some((element) => egal(element, attendue));
  return typeof lue === "string" && lue.includes(String(attendue));
}

const longueurDe = (lue: unknown) => (Array.isArray(lue) || typeof lue === "string" ? lue.length : -1);

/** Applique le critère unique d'une vérification ; rend un message d'échec, ou `undefined` si elle tient. */
export function verifier(corps: unknown, verification: VerificationCorps): string | undefined {
  const lue = extraire(corps, verification.chemin);
  const criteres: readonly [boolean, unknown, () => boolean][] = [
    ["egal" in verification, verification.egal, () => egal(lue, verification.egal)],
    ["contient" in verification, verification.contient, () => contient(lue, verification.contient)],
    [verification.existe !== undefined, verification.existe, () => (lue !== undefined && lue !== null) === verification.existe],
    [verification.auMoins !== undefined, verification.auMoins, () => estNombre(lue) && Number(lue) >= (verification.auMoins ?? 0)],
    [verification.auPlus !== undefined, verification.auPlus, () => estNombre(lue) && Number(lue) <= (verification.auPlus ?? 0)],
    [verification.longueur !== undefined, verification.longueur, () => longueurDe(lue) === verification.longueur],
    [verification.longueurMin !== undefined, verification.longueurMin, () => longueurDe(lue) >= (verification.longueurMin ?? 0)],
  ];
  const critere = criteres.find(([present]) => present);
  if (critere === undefined || critere[2]()) return undefined;
  return `« ${verification.chemin} » vaut ${(JSON.stringify(lue) as string | undefined ?? "undefined").slice(0, 300)} ; attendu ${JSON.stringify(verification)}`;
}

/** Contexte d'exécution d'un scénario : page, requêtes, population par défaut et valeurs connues. */
export interface Execution {
  readonly page: Page; readonly api: APIRequestContext; readonly population: string; readonly valeurs: Valeurs;
}

async function envoyer(execution: Execution, appel: AppelApi): Promise<APIResponse> {
  const { valeurs } = execution;
  const jeton = await jetonPopulation(execution.api, appel.population ?? execution.population);
  const entetes: Record<string, string> = { Authorization: `Bearer ${jeton}`, ...(remplir(appel.entetes ?? {}, valeurs) as Record<string, string>) };
  if (appel.typeContenu !== undefined) entetes["Content-Type"] = appel.typeContenu;
  const fichier = appel.fichier;
  const multipart = fichier === undefined ? undefined : { [fichier.champ]: { name: fichier.nom, mimeType: fichier.type,
    buffer: readFileSync(new URL(`../donnees/${fichier.source}`, import.meta.url)) } };
  return execution.api.fetch(`${ADRESSE_API}${texteRempli(appel.chemin, valeurs)}`, {
    method: appel.methode, headers: entetes, failOnStatusCode: false,
    ...(appel.corps === undefined ? {} : { data: remplir(appel.corps, valeurs) }),
    ...(appel.texte === undefined ? {} : { data: texteRempli(appel.texte, valeurs) }),
    ...(multipart === undefined ? {} : { multipart }),
  });
}

async function corpsDe(reponse: APIResponse): Promise<{ readonly json: unknown; readonly texte: string }> {
  const texte = (await reponse.body()).toString("utf-8");
  try {
    return { json: JSON.parse(texte) as unknown, texte };
  } catch {
    return { json: undefined, texte };
  }
}

type EtapeApi = Extract<Etape, { genre: "api" }>;

async function appelVerifie(execution: Execution, etape: EtapeApi): Promise<void> {
  const reponse = await envoyer(execution, etape.appel);
  const { json, texte } = await corpsDe(reponse);
  const contexte = `${etape.appel.methode} ${texteRempli(etape.appel.chemin, execution.valeurs)} → ${String(reponse.status())} ${texte.slice(0, 400)}`;
  expect(etape.statut, contexte).toContain(reponse.status());
  const echecs = etape.verifier.map((verification) => verifier(json, remplir(verification, execution.valeurs) as VerificationCorps))
    .filter((echec) => echec !== undefined);
  expect(echecs, contexte).toEqual([]);
  etape.texteContient.forEach((attendu) => { expect(texte, contexte).toContain(texteRempli(attendu, execution.valeurs)); });
  for (const [nom, chemin] of Object.entries(etape.memoriser)) {
    const valeur = chemin.startsWith("@") ? reponse.headers()[chemin.slice(1).toLowerCase()] : extraire(json, texteRempli(chemin, execution.valeurs));
    expect(valeur, `${contexte} : mémorisation de « ${nom} » (${chemin})`).toBeDefined();
    execution.valeurs.set(nom, valeur);
  }
}

async function jouerApi(execution: Execution, etape: EtapeApi): Promise<void> {
  if (!etape.repeter) {
    await appelVerifie(execution, etape);
    return;
  }
  // Traitement asynchrone (événement de domaine, calcul différé) : l'appel est rejoué jusqu'à ce que l'attendu tienne.
  await expect(async () => { await appelVerifie(execution, etape); }).toPass({ timeout: DELAI_REPETITION });
}

/** Attend la fin des chargements, puis contrôle la conformité de l'état affiché. */
async function etatConforme(page: Page): Promise<void> {
  await expect(page.getByRole("status").filter({ hasText: CHARGEMENT })).toHaveCount(0);
  await verifierConformite(page);
}

async function naviguer(execution: Execution, chemin: string, titre: string | undefined): Promise<void> {
  await execution.page.goto(texteRempli(chemin, execution.valeurs));
  if (titre !== undefined) {
    await expect(execution.page.getByRole("heading", { level: 1, name: texteRempli(titre, execution.valeurs) })).toBeVisible();
  }
  await etatConforme(execution.page);
}

function zone(execution: Execution, dans: string | undefined) {
  return dans === undefined ? execution.page.locator("body") : execution.page.getByRole("region", { name: texteRempli(dans, execution.valeurs) });
}

type EtapeEcran = Exclude<Etape, EtapeApi>;
type Action = (execution: Execution, etape: EtapeEcran) => Promise<boolean>;

/** Actions à l'écran ; chacune rend vrai si elle a changé l'état affiché (contrôle de conformité dû au prochain constat). */
const ACTIONS: Readonly<Record<EtapeEcran["genre"], Action>> = {
  ecran: async (execution, etape) => {
    const nom = (etape as Extract<Etape, { genre: "ecran" }>).ecran;
    const ecran = ECRANS.find((candidat) => candidat.nom === nom);
    if (ecran === undefined) throw new Error(`Écran inconnu de ecrans.json : ${nom}`);
    await naviguer(execution, ecran.chemin + (etape as Extract<Etape, { genre: "ecran" }>).parametres, ecran.titre);
    return false;
  },
  aller: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "aller" }>;
    await naviguer(execution, lue.chemin, lue.titre);
    return false;
  },
  voir: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "voir" }>;
    // Un texte repris par une option de liste fermée est caché : le constat porte sur la première occurrence affichée.
    await expect(zone(execution, lue.dans).getByText(texteRempli(lue.texte, execution.valeurs)).filter({ visible: true }).first()).toBeVisible();
    return false;
  },
  absent: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "absent" }>;
    await expect(zone(execution, lue.dans).getByText(texteRempli(lue.texte, execution.valeurs))).toHaveCount(0);
    return false;
  },
  ligne: async (execution, etape) => {
    const textes = (etape as Extract<Etape, { genre: "ligne" }>).textes.map((texte) => texteRempli(texte, execution.valeurs));
    const ligne = textes.reduce((rangees, texte) => rangees.filter({ hasText: texte }), execution.page.getByRole("row"));
    await expect(ligne.first()).toBeVisible();
    return false;
  },
  saisir: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "saisir" }>;
    await execution.page.getByLabel(lue.champ, { exact: true }).fill(texteRempli(lue.valeur, execution.valeurs));
    return true;
  },
  choisir: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "choisir" }>;
    await execution.page.getByLabel(lue.champ, { exact: true }).selectOption({ label: texteRempli(lue.option, execution.valeurs) });
    return true;
  },
  cocher: async (execution, etape) => {
    await execution.page.getByLabel((etape as Extract<Etape, { genre: "cocher" }>).champ, { exact: true }).check();
    return true;
  },
  cliquer: async (execution, etape) => {
    const lue = etape as Extract<Etape, { genre: "cliquer" }>;
    await execution.page.getByRole(lue.role, { name: texteRempli(lue.nom, execution.valeurs), exact: true }).click();
    return true;
  },
};

/** Ouvre les pages au nom de la population du scénario (l'administratrice est la session par défaut de la fixture). */
async function sessionDePopulation(execution: Execution): Promise<void> {
  if (execution.population === POPULATION_ADMINISTRATEUR) return;
  const jeton = await jetonPopulation(execution.api, execution.population);
  await execution.page.addInitScript(([cle, valeur]) => { sessionStorage.setItem(cle, valeur); }, [CLE_JETON, jeton] as const);
}

const CONSTATS = new Set(["voir", "absent", "ligne"]);
/** Une navigation contrôle elle-même l'état qu'elle affiche. */
const NAVIGATIONS = new Set(["ecran", "aller"]);

/** Joue les étapes d'un scénario dans l'ordre ; chaque état d'écran modifié est contrôlé une fois constaté (ou à la fin). */
export async function jouerScenario(page: Page, api: APIRequestContext, scenario: Scenario): Promise<void> {
  const valeurs: Valeurs = new Map<string, unknown>(Object.entries(INDEX_EXIGENCES.constantes));
  Object.entries(scenario.variables).forEach(([nom, gabarit]) => valeurs.set(nom, valeurUnique(gabarit)));
  const execution: Execution = { page, api, population: scenario.population, valeurs };
  await sessionDePopulation(execution);
  let etatModifie = false;
  for (const etape of scenario.etapes) {
    if (etape.genre === "api") {
      await jouerApi(execution, etape);
      continue;
    }
    const modifie = await ACTIONS[etape.genre](execution, etape);
    if (CONSTATS.has(etape.genre) && etatModifie) await etatConforme(page);
    etatModifie = modifie || (etatModifie && !CONSTATS.has(etape.genre) && !NAVIGATIONS.has(etape.genre));
  }
  if (etatModifie) await etatConforme(page);
}
