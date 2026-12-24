import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { RecetteGateway } from "../recette/application/port/RecetteGateway";
import type {
  AllergeneCalcule, Composante, DenreeProposee, FicheRecette, FiltresBottin, IngredientVersion, NouvelleRecette, PageListe, Recette, RecetteResume,
  Reference, References, SaisieBrouillon, Substitutions, VersionRecette,
} from "../recette/domaine/modele/Recette";
import { versDemandeBrouillon, versNombre } from "../recette/infrastructure/mappeur/mappeurRecette";
import type { DepotPhoto, Photo } from "../recette/domaine/modele/Photo";

const TAILLE = 20;

function reference(id: string, code: string, [fr, en]: readonly [string, string], estEnVigueur = true): Reference {
  return { id, code, libelles: { "fr-CA": fr, "en-CA": en }, estEnVigueur };
}

export const CASSEROLE = reference("t-cas", "CASSEROLE", ["Casserole", "Casserole"]);
export const VEGETARIEN = reference("t-veg", "VEGETARIEN", ["Végétarien", "Vegetarian"]);
export const GRILLADE_RETIREE = reference("t-gri", "GRILLADE", ["Grillade", "Grill"], false);
export const KG = reference("u-kg", "KG", ["kg", "kg"]);
export const G = reference("u-g", "G", ["g", "g"]);
export const ML = reference("u-ml", "ML", ["ml", "ml"]);
export const LITRE = reference("u-l", "L", ["l", "l"]);
export const UNITE = reference("u-un", "UNITE", ["Unité", "Unit"]);
export const LAIT = reference("a-lait", "LAIT", ["Lait", "Milk"]);
export const BLE = reference("a-ble", "BLE_TRITICALE", ["Blé et triticale", "Wheat and triticale"]);
export const GLUTEN = reference("a-glu", "GLUTEN", ["Sources de gluten", "Gluten sources"]);
export const NOIX = reference("a-noix", "NOIX", ["Noix", "Tree nuts"]);
export const OEUFS = reference("a-oeuf", "OEUFS", ["Œufs", "Eggs"]);
export const FOUR = reference("m-four", "FOUR", ["Four", "Oven"]);
export const LOUCHE = reference("us-louche", "LOUCHE_6", ["Louche n° 6", "No. 6 ladle"]);
export const SOJA = reference("a-soja", "SOJA", ["Soja", "Soy"]);
export const PROTEINES = reference("c-pro", "PROTEINES", ["Protéines", "Proteins"]);
export const LAITIERS = reference("c-lai", "LAITIERS", ["Produits laitiers", "Dairy"]);
export const EPICERIE = reference("c-epi", "EPICERIE", ["Épicerie", "Grocery"]);

export const REFERENCES_RECETTE: References = { typesPlat: [CASSEROLE, VEGETARIEN, GRILLADE_RETIREE], modesCuisson: [FOUR],
  ustensiles: [LOUCHE], unites: [KG, G, ML, LITRE, UNITE], allergenes: [LAIT, BLE, GLUTEN, NOIX, OEUFS, SOJA],
  categories: [PROTEINES, LAITIERS, EPICERIE] };

/** Denrée du catalogue de la doublure : unités convertibles vers l'unité principale (facteur) et allergènes. */
interface DenreeCatalogue extends DenreeProposee {
  readonly categorieId: string;
  readonly facteurs: Readonly<Record<string, number>>;
  readonly allergenes: readonly { readonly allergeneId: string; readonly presence: "CONTIENT" | "TRACES" }[];
}

export const POULET: DenreeCatalogue = { id: "d-poulet", code: "POULET-DESOSSE", nom: "Poitrine de poulet désossée", unitePrincipaleId: KG.id,
  categorieId: PROTEINES.id, unites: [KG.id, G.id], facteurs: { [KG.id]: 1, [G.id]: 0.001 }, allergenes: [] };
export const TOFU: DenreeCatalogue = { id: "d-tofu", code: "TOFU-FERME", nom: "Tofu ferme", unitePrincipaleId: KG.id, categorieId: PROTEINES.id,
  unites: [KG.id], facteurs: { [KG.id]: 1 }, allergenes: [{ allergeneId: SOJA.id, presence: "CONTIENT" }] };
export const DINDE: DenreeCatalogue = { id: "d-dinde", code: "DINDE-HACHEE", nom: "Dinde hachée", unitePrincipaleId: KG.id,
  categorieId: PROTEINES.id, unites: [KG.id], facteurs: { [KG.id]: 1 }, allergenes: [] };
export const LAIT_2: DenreeCatalogue = { id: "d-lait", code: "LAIT-2", nom: "Lait 2 %", unitePrincipaleId: LITRE.id, categorieId: LAITIERS.id,
  unites: [LITRE.id, ML.id],
  facteurs: { [LITRE.id]: 1, [ML.id]: 0.001 }, allergenes: [{ allergeneId: LAIT.id, presence: "CONTIENT" }] };
export const FARINE: DenreeCatalogue = { id: "d-farine", code: "FARINE-TU", nom: "Farine tout usage", unitePrincipaleId: KG.id, categorieId: EPICERIE.id,
  unites: [KG.id],
  facteurs: { [KG.id]: 1 }, allergenes: [{ allergeneId: BLE.id, presence: "CONTIENT" }, { allergeneId: GLUTEN.id, presence: "CONTIENT" }] };
export const BISCUITS: DenreeCatalogue = { id: "d-biscuit", code: "BISCUIT-AVOINE", nom: "Biscuits à l'avoine", unitePrincipaleId: UNITE.id,
  categorieId: EPICERIE.id, unites: [UNITE.id], facteurs: { [UNITE.id]: 1 },
  allergenes: [{ allergeneId: BLE.id, presence: "CONTIENT" }, { allergeneId: OEUFS.id, presence: "CONTIENT" },
    { allergeneId: NOIX.id, presence: "TRACES" }] };
const DENREES: readonly DenreeCatalogue[] = [POULET, TOFU, DINDE, LAIT_2, FARINE, BISCUITS];

interface SubstitutStocke {
  readonly denreeId: string;
  readonly quantite: number;
  readonly uniteId: string;
}

interface IngredientStocke extends SubstitutStocke {
  readonly precision: string | null;
  readonly substituts?: readonly SubstitutStocke[];
}

/** Contenu stocké d'une version (saisie du brouillon), sans les calculs faits à la lecture. */
interface ContenuStocke {
  readonly numero: number;
  readonly etat: VersionRecette["etat"];
  readonly creeeLe: string;
  readonly activeeLe: string | null;
  readonly remplaceeLe: string | null;
  readonly portionsBase: number;
  readonly portion: VersionRecette["portion"];
  readonly pertePreparation: number;
  readonly perteCuisson: number;
  readonly modeCuissonId: string | null;
  readonly tempsPreparation: number | null;
  readonly tempsCuisson: number | null;
  readonly temperatureCuisson: number | null;
  readonly consigneMaintien: string | null;
  readonly temperatureMaintien: number | null;
  readonly dureeMaintien: number | null;
  readonly ingredients: readonly IngredientStocke[];
  readonly etapes: readonly string[];
  readonly ustensiles: readonly { readonly ustensileId: string; readonly nombre: number }[];
}

export interface RecetteStockee {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly version: number;
  readonly versions: readonly ContenuStocke[];
}

const CONTENU_POULET: Omit<ContenuStocke, "numero" | "etat" | "creeeLe" | "activeeLe" | "remplaceeLe"> = {
  portionsBase: 10, portion: { valeur: 250, uniteId: ML.id }, pertePreparation: 5, perteCuisson: 10, modeCuissonId: FOUR.id,
  tempsPreparation: null, tempsCuisson: 35, temperatureCuisson: 180, consigneMaintien: "Garder à 60 °C ou plus", temperatureMaintien: 60,
  dureeMaintien: 120,
  ingredients: [{ denreeId: POULET.id, quantite: 1.5, uniteId: KG.id, precision: "en dés" },
    { denreeId: LAIT_2.id, quantite: 500, uniteId: ML.id, precision: null }, { denreeId: FARINE.id, quantite: 0.06, uniteId: KG.id, precision: null }],
  etapes: ["Saisir le poulet.", "Préparer la sauce.", "Cuire au four."], ustensiles: [{ ustensileId: LOUCHE.id, nombre: 1 }],
};

export const POULET_A_LA_CREME: RecetteStockee = { id: "r-poulet", nom: "Poulet à la crème", typePlatId: CASSEROLE.id, version: 3, versions: [
  { ...CONTENU_POULET, numero: 1, etat: "REMPLACEE", creeeLe: "2026-10-01T15:00:00Z", activeeLe: "2026-10-02T15:00:00Z",
    remplaceeLe: "2026-11-02T15:00:00Z", tempsCuisson: 40 },
  { ...CONTENU_POULET, numero: 2, etat: "ACTIVE", creeeLe: "2026-11-01T15:00:00Z", activeeLe: "2026-11-02T15:00:00Z", remplaceeLe: null },
] };

const CONTENU_VIDE: Omit<ContenuStocke, "numero" | "etat" | "creeeLe" | "activeeLe" | "remplaceeLe"> = { portionsBase: 12, portion: null,
  pertePreparation: 0, perteCuisson: 0, modeCuissonId: null, tempsPreparation: null, tempsCuisson: null, temperatureCuisson: null,
  consigneMaintien: null, temperatureMaintien: null, dureeMaintien: null, ingredients: [], etapes: [], ustensiles: [] };

export const POUDING: RecetteStockee = { id: "r-pouding", nom: "Pouding aux biscuits", typePlatId: VEGETARIEN.id, version: 1, versions: [
  { ...CONTENU_VIDE, numero: 1, etat: "ACTIVE", creeeLe: "2026-11-01T15:00:00Z", activeeLe: "2026-11-01T16:00:00Z", remplaceeLe: null,
    ingredients: [{ denreeId: BISCUITS.id, quantite: 24, uniteId: UNITE.id, precision: null }], etapes: ["Émietter les biscuits."] },
  { ...CONTENU_VIDE, numero: 2, etat: "BROUILLON", creeeLe: "2026-11-20T15:00:00Z", activeeLe: null, remplaceeLe: null,
    ingredients: [{ denreeId: BISCUITS.id, quantite: 24, uniteId: UNITE.id, precision: null },
      { denreeId: LAIT_2.id, quantite: 1, uniteId: LITRE.id, precision: null }], etapes: ["Émietter les biscuits.", "Ajouter le lait."] },
] };

/** Gabarit (EF-02) : le poulet se remplace par le tofu ou la dinde. */
export const SAUTE: RecetteStockee = { id: "r-saute", nom: "Sauté de protéines", typePlatId: CASSEROLE.id, version: 2, versions: [
  { ...CONTENU_VIDE, portionsBase: 10, numero: 1, etat: "ACTIVE", creeeLe: "2026-12-01T15:00:00Z", activeeLe: "2026-12-01T16:00:00Z",
    remplaceeLe: null, etapes: ["Saisir la protéine.", "Ajouter le lait."],
    ingredients: [{ denreeId: POULET.id, quantite: 1.5, uniteId: KG.id, precision: "en lanières",
      substituts: [{ denreeId: TOFU.id, quantite: 1.2, uniteId: KG.id }, { denreeId: DINDE.id, quantite: 1.5, uniteId: KG.id }] },
    { denreeId: LAIT_2.id, quantite: 300, uniteId: ML.id, precision: null }] },
] };

export const CREPES: RecetteStockee = { id: "r-crepes", nom: "Crêpes", typePlatId: VEGETARIEN.id, version: 0, versions: [
  { ...CONTENU_VIDE, numero: 1, etat: "BROUILLON", creeeLe: "2026-11-25T15:00:00Z", activeeLe: null, remplaceeLe: null },
] };

/** Contenu initial ; `panne` fait échouer le bottin, les recettes et les versions. */
export interface ContenuRecettes {
  readonly recettes?: readonly RecetteStockee[];
  readonly panne?: Error;
  /** Photographies initiales, par identifiant de recette (VF-04b). */
  readonly photos?: Readonly<Record<string, readonly Photo[]>>;
}

function refuser(erreurs: readonly ErreurDeChamp[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
}

function executer<T>(action: () => T): Promise<T> {
  try {
    return Promise.resolve(action());
  } catch (erreur) {
    return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
  }
}

function normaliser(nom: string): string {
  return nom.trim().replace(/\s+/g, " ").toLocaleLowerCase("fr-CA");
}

function arrondir(valeur: number): number {
  return Math.round(valeur * 1000) / 1000;
}

function denree(id: string): DenreeCatalogue | undefined {
  return DENREES.find((candidate) => candidate.id === id);
}

function etatDe(recette: RecetteStockee): Recette["etat"] {
  const active = recette.versions.some((version) => version.etat === "ACTIVE");
  const brouillon = recette.versions.some((version) => version.etat === "BROUILLON");
  if (!active) return "BROUILLON";
  return brouillon ? "PROPOSEE" : "ACTIVE";
}

function numeroDe(recette: RecetteStockee, etat: ContenuStocke["etat"]): number | null {
  return recette.versions.find((version) => version.etat === etat)?.numero ?? null;
}

/** Allergènes calculés : union des denrées des ingrédients ; CONTIENT l'emporte sur TRACES (CA-13). */
function allergenesDe(contenu: Pick<ContenuStocke, "ingredients">): readonly AllergeneCalcule[] {
  const sources = contenu.ingredients.map((ingredient) => denree(ingredient.denreeId)).filter((source) => source !== undefined);
  const apports = sources.flatMap((source) => source.allergenes.map((allergene) => ({ ...allergene, nom: source.nom })));
  const calcules = new Map<string, AllergeneCalcule>();
  for (const apport of apports) {
    const connu = calcules.get(apport.allergeneId);
    const presence = connu?.presence === "CONTIENT" || apport.presence === "CONTIENT" ? "CONTIENT" : "TRACES";
    calcules.set(apport.allergeneId, { allergeneId: apport.allergeneId, presence,
      denrees: [...new Set([...(connu?.denrees ?? []), apport.nom])] });
  }
  return [...calcules.values()];
}

/** Ligne effective : la denrée prévue, ou le substitut choisi avec sa quantité ; un choix non prévu est refusé (400). */
function effectif(ingredient: IngredientStocke, choix: string | undefined): IngredientStocke {
  if (choix === undefined || choix === ingredient.denreeId) return ingredient;
  const substitut = (ingredient.substituts ?? []).find((candidat) => candidat.denreeId === choix);
  if (substitut === undefined) throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "substitution", code: "recette.substitution.non-prevue" }]);
  return { ...substitut, precision: ingredient.precision };
}

function composante(source: SubstitutStocke, estPrevue: boolean, retenue: string): Composante {
  const catalogue = denree(source.denreeId);
  return { denreeId: source.denreeId, code: catalogue?.code ?? null, nom: catalogue?.nom ?? null,
    quantite: { valeur: source.quantite, uniteId: source.uniteId }, allergenes: catalogue?.allergenes ?? [], estPrevue,
    estRetenue: source.denreeId === retenue };
}

function composantesDe(prevu: IngredientStocke | undefined, retenue: string): readonly Composante[] {
  const substituts = prevu?.substituts ?? [];
  if (prevu === undefined || substituts.length === 0) return [];
  return [composante(prevu, true, retenue), ...substituts.map((substitut) => composante(substitut, false, retenue))];
}

function affichee(recette: RecetteStockee): ContenuStocke | undefined {
  return recette.versions.find((version) => version.etat === "ACTIVE") ?? recette.versions.find((version) => version.etat === "BROUILLON");
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 404, 409 de version ou d'état, 422 d'activation). */
export class RecetteMemoire implements RecetteGateway {
  private readonly recettes: RecetteStockee[];
  /** Simule l'enregistrement d'une autre personne entre la lecture et l'écriture (ADR 0040). */
  conflit = false;
  readonly filtres: FiltresBottin[] = [];
  readonly lectures: { readonly numero: number; readonly portions: number | null; readonly substitutions?: Substitutions }[] = [];
  readonly brouillons: unknown[] = [];

  constructor(private readonly contenu: ContenuRecettes = {}) {
    this.recettes = [...(contenu.recettes ?? [POULET_A_LA_CREME, POUDING, CREPES])];
    this.photos = new Map(Object.entries(contenu.photos ?? {}).map(([id, liste]) => [id, [...liste]]));
  }

  lireReferences(): Promise<References> {
    return Promise.resolve(REFERENCES_RECETTE);
  }

  proposerDenrees(recherche: string): Promise<readonly DenreeProposee[]> {
    return executer(() => {
      refuser(recherche.trim().length < 2 ? [{ champ: "recherche", code: "recette.recherche.invalide" }] : []);
      const texte = normaliser(recherche);
      return DENREES.filter((candidate) => normaliser(candidate.nom).includes(texte) || normaliser(candidate.code).includes(texte))
        .map(({ id, code, nom, unitePrincipaleId, unites }) => ({ id, code, nom, unitePrincipaleId, unites }));
    });
  }

  listerRecettes(filtres: FiltresBottin, numero: number): Promise<PageListe<RecetteResume>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    this.filtres.push(filtres);
    const retenues = this.recettes.map((recette) => this.resume(recette)).filter((resume) => this.retient(resume, filtres))
      .sort((a, b) => a.nom.localeCompare(b.nom, "fr-CA"));
    return Promise.resolve({ elements: retenues.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
      totalPages: Math.max(1, Math.ceil(retenues.length / TAILLE)), total: retenues.length });
  }

  creerRecette(nouvelle: NouvelleRecette): Promise<string> {
    return executer(() => {
      const portions = versNombre(nouvelle.portionsBase);
      refuser([...this.erreursFiche(nouvelle),
        ...(portions === null || !Number.isInteger(portions) || portions < 1 || portions > 10_000
          ? [{ champ: "portionsBase", code: "recette.portions.invalides" }] : [])]);
      if (this.recettes.some((recette) => normaliser(recette.nom) === normaliser(nouvelle.nom))) {
        throw new ErreurApi(409, "recette.mets.deja-existant");
      }
      const id = `r-${String(this.recettes.length + 1)}`;
      this.recettes.push({ id, nom: nouvelle.nom.trim(), typePlatId: nouvelle.typePlatId, version: 0, versions: [
        { ...CONTENU_VIDE, portionsBase: portions ?? 1, numero: 1, etat: "BROUILLON", creeeLe: "2026-12-04T15:00:00Z", activeeLe: null,
          remplaceeLe: null }] });
      return id;
    });
  }

  lireRecette(id: string): Promise<Recette> {
    return executer(() => {
      const recette = this.recette(id);
      return { id: recette.id, nom: recette.nom, typePlatId: recette.typePlatId, etat: etatDe(recette),
        versionActive: numeroDe(recette, "ACTIVE"), versionBrouillon: numeroDe(recette, "BROUILLON"), version: recette.version,
        versions: recette.versions.map(({ numero, etat, creeeLe, activeeLe, remplaceeLe }) => ({ numero, etat, creeeLe, activeeLe, remplaceeLe })) };
    });
  }

  modifierFiche(id: string, fiche: FicheRecette, version: number): Promise<void> {
    return executer(() => {
      const recette = this.recette(id);
      this.verifierVersion(version, recette.version);
      refuser(this.erreursFiche(fiche));
      this.remplacer(recette, { ...recette, nom: fiche.nom.trim(), typePlatId: fiche.typePlatId, version: version + 1 });
    });
  }

  ouvrirVersion(id: string, version: number): Promise<number> {
    return executer(() => {
      const recette = this.recette(id);
      this.verifierVersion(version, recette.version);
      const active = recette.versions.find((candidate) => candidate.etat === "ACTIVE");
      if (numeroDe(recette, "BROUILLON") !== null) throw new ErreurApi(409, "recette.brouillon.deja-ouvert");
      if (active === undefined) throw new ErreurApi(409, "recette.version.aucune-active");
      const numero = recette.versions.length + 1;
      this.remplacer(recette, { ...recette, version: version + 1, versions: [...recette.versions,
        { ...active, numero, etat: "BROUILLON", creeeLe: "2026-12-04T15:00:00Z", activeeLe: null, remplaceeLe: null }] });
      return numero;
    });
  }

  lireVersion(id: string, numero: number, portions: number | null, substitutions: Substitutions = {}): Promise<VersionRecette> {
    return executer(() => {
      this.lectures.push({ numero, portions, substitutions });
      const contenu = this.recette(id).versions.find((candidate) => candidate.numero === numero);
      if (contenu === undefined) throw new ErreurApi(404, "recette.version.introuvable");
      return this.versionLue(contenu, portions ?? contenu.portionsBase, substitutions);
    });
  }

  modifierBrouillon(id: string, saisie: SaisieBrouillon, version: number): Promise<void> {
    return executer(() => {
      const recette = this.recette(id);
      this.verifierVersion(version, recette.version);
      const demande = versDemandeBrouillon(saisie) as Omit<ContenuStocke, "numero" | "etat" | "creeeLe" | "activeeLe" | "remplaceeLe">;
      const brouillon = recette.versions.find((candidate) => candidate.etat === "BROUILLON");
      if (brouillon === undefined) throw new ErreurApi(409, "recette.brouillon.absent");
      refuser(this.erreursBrouillon(demande));
      this.brouillons.push(demande);
      this.remplacer(recette, { ...recette, version: version + 1,
        versions: recette.versions.map((candidate) => (candidate === brouillon ? { ...brouillon, ...demande } : candidate)) });
    });
  }

  activerBrouillon(id: string, version: number): Promise<void> {
    return executer(() => {
      const recette = this.recette(id);
      this.verifierVersion(version, recette.version);
      const brouillon = recette.versions.find((candidate) => candidate.etat === "BROUILLON");
      if (brouillon === undefined) throw new ErreurApi(409, "recette.brouillon.absent");
      if (brouillon.ingredients.length === 0 || brouillon.etapes.length === 0) throw new ErreurApi(422, "recette.version.incomplete");
      const instant = "2026-12-04T16:00:00Z";
      this.remplacer(recette, { ...recette, version: version + 1, versions: recette.versions.map((candidate) => {
        if (candidate === brouillon) return { ...candidate, etat: "ACTIVE" as const, activeeLe: instant };
        return candidate.etat === "ACTIVE" ? { ...candidate, etat: "REMPLACEE" as const, remplaceeLe: instant } : candidate;
      }) });
    });
  }

  private resume(recette: RecetteStockee): RecetteResume {
    const contenu = affichee(recette);
    return { id: recette.id, nom: recette.nom, typePlatId: recette.typePlatId, etat: etatDe(recette),
      versionActive: numeroDe(recette, "ACTIVE"), versionBrouillon: numeroDe(recette, "BROUILLON"), portionsBase: contenu?.portionsBase ?? 0,
      estGabarit: contenu?.ingredients.some((ingredient) => (ingredient.substituts ?? []).length > 0) === true,
      allergenes: contenu === undefined ? [] : allergenesDe(contenu).map(({ allergeneId, presence }) => ({ allergeneId, presence })) };
  }

  private retient(resume: RecetteResume, filtres: FiltresBottin): boolean {
    return normaliser(resume.nom).includes(normaliser(filtres.recherche))
      && (filtres.typePlatId === "" || resume.typePlatId === filtres.typePlatId)
      && (filtres.allergeneExcluId === "" || !resume.allergenes.some((allergene) => allergene.allergeneId === filtres.allergeneExcluId))
      && (filtres.etat === "" || resume.etat === filtres.etat);
  }

  private versionLue(contenu: ContenuStocke, portions: number, substitutions: Substitutions): VersionRecette {
    const facteur = portions / contenu.portionsBase;
    const effectifs = contenu.ingredients.map((ingredient, rang) => effectif(ingredient, substitutions[rang + 1]));
    const ingredients = effectifs.map((ingredient, rang): IngredientVersion => {
      const source = denree(ingredient.denreeId);
      const conversion = source?.facteurs[ingredient.uniteId];
      return { rang: rang + 1, denreeId: ingredient.denreeId, code: source?.code ?? "", nom: source?.nom ?? "",
        categorieId: source?.categorieId ?? null, quantite: ingredient.quantite,
        uniteId: ingredient.uniteId, precision: ingredient.precision, quantiteAProduire: arrondir(ingredient.quantite * facteur),
        enUnitePrincipale: conversion === undefined || source === undefined ? null
          : { valeur: arrondir(ingredient.quantite * conversion * facteur), uniteId: source.unitePrincipaleId },
        conversionAbsente: conversion === undefined, composantes: composantesDe(contenu.ingredients[rang], ingredient.denreeId) };
    });
    return { ...contenu, rendement: ((100 - contenu.pertePreparation) * (100 - contenu.perteCuisson)) / 100,
      echelle: { portions, facteur: Math.round(facteur * 10_000) / 10_000 },
      estGabarit: contenu.ingredients.some((ingredient) => (ingredient.substituts ?? []).length > 0), ingredients,
      allergenes: allergenesDe({ ingredients: effectifs }) };
  }

  private erreursFiche(fiche: FicheRecette): readonly ErreurDeChamp[] {
    return [...(fiche.nom.trim().length < 2 ? [{ champ: "nom", code: "recette.mets.nom-invalide" }] : []),
      ...(REFERENCES_RECETTE.typesPlat.some((type) => type.id === fiche.typePlatId) ? [] : [{ champ: "typePlatId", code: "recette.type-plat.inconnu" }])];
  }

  private erreursBrouillon(demande: Omit<ContenuStocke, "numero" | "etat" | "creeeLe" | "activeeLe" | "remplaceeLe">): readonly ErreurDeChamp[] {
    const portions = demande.portionsBase as number | null;
    return [
      ...(portions === null || portions < 1 ? [{ champ: "portionsBase", code: "recette.portions.invalides" }] : []),
      ...(demande.ingredients.some((ingredient) => denree(ingredient.denreeId) === undefined)
        ? [{ champ: "ingredients", code: "recette.ingredient.denree-inconnue" }] : []),
      ...(demande.ingredients.some((ingredient) => denree(ingredient.denreeId)?.unites.includes(ingredient.uniteId) === false)
        ? [{ champ: "ingredients[0].uniteId", code: "recette.ingredient.unite-sans-conversion" }] : []),
      ...(demande.etapes.some((etape) => etape.trim() === "") ? [{ champ: "etapes", code: "recette.etape.texte-invalide" }] : []),
    ];
  }

  /** Photographies par recette ; le binaire mémorisé est le fichier déposé (le serveur, lui, le réencode). */
  private readonly photos: Map<string, Photo[]>;
  private readonly binaires = new Map<string, Blob>();
  readonly depots: { readonly typeMedia: string; readonly texteRemplacement: string }[] = [];

  listerPhotos(id: string): Promise<readonly Photo[]> {
    return executer(() => {
      this.recette(id);
      return [...(this.photos.get(id) ?? [])];
    });
  }

  lirePhoto(id: string, photoId: string): Promise<Blob> {
    return executer(() => {
      this.photo(id, photoId);
      return this.binaires.get(photoId) ?? new Blob(["image"], { type: "image/jpeg" });
    });
  }

  ajouterPhoto(id: string, depot: DepotPhoto): Promise<Photo> {
    return executer(() => {
      this.recette(id);
      const album = this.photos.get(id) ?? [];
      const texte = depot.texteRemplacement.trim();
      const format = ["image/jpeg", "image/png"].includes(depot.fichier.type) ? [] : [{ champ: "photo", code: "recette.photo.format-invalide" }];
      refuser([...(texte.length === 0 || texte.length > 250 ? [{ champ: "texteRemplacement", code: "recette.photo.texte-invalide" }] : []),
        ...format]);
      if (album.length >= 10) throw new ErreurApi(422, "recette.photo.plafond-atteint");
      const photo: Photo = { id: `photo-${id}-${String(album.length + 1)}`, rang: (album.at(-1)?.rang ?? 0) + 1, texteRemplacement: texte,
        typeMedia: depot.fichier.type, largeur: 800, hauteur: 600, octets: depot.fichier.size, version: 0 };
      this.depots.push({ typeMedia: depot.fichier.type, texteRemplacement: texte });
      this.binaires.set(photo.id, depot.fichier);
      this.photos.set(id, [...album, photo]);
      return photo;
    });
  }

  modifierTextePhoto(id: string, photoId: string, texteRemplacement: string, version: number): Promise<void> {
    return executer(() => {
      const photo = this.photo(id, photoId);
      const texte = texteRemplacement.trim();
      refuser(texte.length === 0 || texte.length > 250 ? [{ champ: "texteRemplacement", code: "recette.photo.texte-invalide" }] : []);
      this.verifierVersion(version, photo.version);
      this.photos.set(id, (this.photos.get(id) ?? []).map((autre) => autre.id === photoId
        ? { ...autre, texteRemplacement: texte, version: autre.version + 1 } : autre));
    });
  }

  retirerPhoto(id: string, photoId: string): Promise<void> {
    return executer(() => {
      this.photo(id, photoId);
      this.photos.set(id, (this.photos.get(id) ?? []).filter((autre) => autre.id !== photoId));
      this.binaires.delete(photoId);
    });
  }

  private photo(id: string, photoId: string): Photo {
    this.recette(id);
    const photo = this.photos.get(id)?.find((candidate) => candidate.id === photoId);
    if (photo === undefined) throw new ErreurApi(404, "recette.photo.introuvable");
    return photo;
  }

  private recette(id: string): RecetteStockee {
    if (this.contenu.panne !== undefined) throw this.contenu.panne;
    const recette = this.recettes.find((candidate) => candidate.id === id);
    if (recette === undefined) throw new ErreurApi(404, "recette.recette.introuvable");
    return recette;
  }

  private remplacer(ancienne: RecetteStockee, nouvelle: RecetteStockee): void {
    this.recettes[this.recettes.indexOf(ancienne)] = nouvelle;
  }

  private verifierVersion(lue: number, courante: number): void {
    if (this.conflit || lue !== courante) {
      this.conflit = false;
      throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Julie Gagnon", modifieLe: "2026-12-04T15:00:00Z" });
    }
  }
}
