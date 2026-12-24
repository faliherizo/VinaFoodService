import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type {
  Composante, DenreeProposee, FicheRecette, IngredientVersion, JalonsVersion, NouvelleRecette, PageListe, Recette, RecetteResume, Reference,
  References, SaisieBrouillon, SaisieIngredient, Substitutions, VersionRecette,
} from "../../domaine/modele/Recette";
import type { Photo } from "../../domaine/modele/Photo";
import type {
  AllergeneDto, ComposanteDto, DenreeProposeeDto, IngredientDto, JalonsVersionDto, PageDto, PhotoDto, RecetteDto, RecetteResumeDto, ReferenceDto, ReferencesDto,
  VersionRecetteDto,
} from "../dto/RecetteDto";

function versReference(dto: ReferenceDto): Reference {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {}, estEnVigueur: dto.estEnVigueur };
}

function versReferencesDe(dtos: readonly ReferenceDto[] | null | undefined): readonly Reference[] {
  return (dtos ?? []).map(versReference);
}

export function versReferences(dto: ReferencesDto): References {
  return { typesPlat: versReferencesDe(dto.typesPlat), modesCuisson: versReferencesDe(dto.modesCuisson),
    ustensiles: versReferencesDe(dto.ustensiles), unites: versReferencesDe(dto.unites), allergenes: versReferencesDe(dto.allergenes),
    categories: versReferencesDe(dto.categories) };
}

export function versDenreeProposee(dto: DenreeProposeeDto): DenreeProposee {
  return { id: dto.id, code: dto.code, nom: dto.nom, unitePrincipaleId: dto.unitePrincipaleId, unites: dto.unites ?? [dto.unitePrincipaleId] };
}

export function versPage<D, T>(dto: PageDto<D>, convertir: (element: D) => T): PageListe<T> {
  return { elements: dto.elements.map(convertir), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

export function versResume(dto: RecetteResumeDto): RecetteResume {
  return { id: dto.id, nom: dto.nom, typePlatId: dto.typePlatId, etat: dto.etat, versionActive: dto.versionActive ?? null,
    versionBrouillon: dto.versionBrouillon ?? null, portionsBase: dto.portionsBase, estGabarit: dto.estGabarit === true,
    allergenes: versAllergenes(dto.allergenes) };
}

function versJalons(dto: JalonsVersionDto): JalonsVersion {
  return { numero: dto.numero, etat: dto.etat, creeeLe: dto.creeeLe, activeeLe: dto.activeeLe ?? null, remplaceeLe: dto.remplaceeLe ?? null };
}

export function versRecette(dto: RecetteDto): Recette {
  return { id: dto.id, nom: dto.nom, typePlatId: dto.typePlatId, etat: dto.etat, versionActive: dto.versionActive ?? null,
    versionBrouillon: dto.versionBrouillon ?? null, version: dto.version,
    versions: [...(dto.versions ?? [])].map(versJalons).sort((a, b) => a.numero - b.numero) };
}

function versAllergenes(dtos: readonly AllergeneDto[] | null | undefined): Composante["allergenes"] {
  return (dtos ?? []).map((allergene) => ({ allergeneId: allergene.allergeneId, presence: allergene.presence }));
}

function versComposante(dto: ComposanteDto): Composante {
  return { denreeId: dto.denreeId, code: dto.code ?? null, nom: dto.nom ?? null, quantite: { valeur: dto.quantite, uniteId: dto.uniteId },
    allergenes: versAllergenes(dto.allergenes), estPrevue: dto.estPrevue, estRetenue: dto.estRetenue };
}

function versIngredient(dto: IngredientDto): IngredientVersion {
  return { rang: dto.rang, denreeId: dto.denreeId, code: dto.code, nom: dto.nom, categorieId: dto.categorieId ?? null,
    quantite: dto.quantite, uniteId: dto.uniteId, precision: dto.precision ?? null, quantiteAProduire: dto.quantiteAProduire,
    enUnitePrincipale: dto.enUnitePrincipale ?? null, conversionAbsente: dto.conversionAbsente === true,
    composantes: (dto.composantes ?? []).map(versComposante) };
}

type CuissonEtMaintien = Pick<VersionRecette, "modeCuissonId" | "tempsPreparation" | "tempsCuisson" | "temperatureCuisson"
  | "consigneMaintien" | "temperatureMaintien" | "dureeMaintien">;

function versCuissonEtMaintien(dto: VersionRecetteDto): CuissonEtMaintien {
  return { modeCuissonId: dto.modeCuissonId ?? null, tempsPreparation: dto.tempsPreparation ?? null, tempsCuisson: dto.tempsCuisson ?? null,
    temperatureCuisson: dto.temperatureCuisson ?? null, consigneMaintien: dto.consigneMaintien ?? null,
    temperatureMaintien: dto.temperatureMaintien ?? null, dureeMaintien: dto.dureeMaintien ?? null };
}

export function versVersion(dto: VersionRecetteDto): VersionRecette {
  return { ...versJalons(dto), ...versCuissonEtMaintien(dto), portionsBase: dto.portionsBase, portion: dto.portion ?? null,
    pertePreparation: dto.pertePreparation, perteCuisson: dto.perteCuisson, rendement: dto.rendement,
    echelle: { portions: dto.echelle.portions, facteur: dto.echelle.facteur }, estGabarit: dto.estGabarit === true,
    ingredients: [...(dto.ingredients ?? [])].sort((a, b) => a.rang - b.rang).map(versIngredient), etapes: dto.etapes ?? [],
    ustensiles: dto.ustensiles ?? [],
    allergenes: (dto.allergenes ?? []).map((allergene) => ({ allergeneId: allergene.allergeneId, presence: allergene.presence,
      denrees: allergene.denrees ?? [] })) };
}

/** Nombre saisi (virgule décimale admise) ; vide ou illisible : `null`, que le serveur refuse en nommant le champ. */
export function versNombre(saisie: string): number | null {
  const texte = saisie.trim().replace(",", ".");
  if (texte === "") return null;
  const nombre = Number(texte);
  return Number.isFinite(nombre) ? nombre : null;
}

function texteOuNul(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie;
}

export function versDemandeRecette(nouvelle: NouvelleRecette): unknown {
  return { nom: nouvelle.nom, typePlatId: texteOuNul(nouvelle.typePlatId), portionsBase: versNombre(nouvelle.portionsBase) };
}

export function versDemandeFiche(fiche: FicheRecette): unknown {
  return { nom: fiche.nom, typePlatId: texteOuNul(fiche.typePlatId) };
}

/**
 * Lecteur des nombres d'un brouillon : un champ vide est absent (`null`) ; un texte illisible (« 1,5 kg ») n'est jamais envoyé
 * comme absent : il est retenu et refusé comme le serveur le ferait, en nommant son champ.
 */
class LecteurNombres {
  private readonly illisibles = new Set<string>();

  lire(saisie: string, champ: string): number | null {
    const nombre = versNombre(saisie);
    if (nombre === null && saisie.trim() !== "") this.illisibles.add(champ);
    return nombre;
  }

  verifier(): void {
    if (this.illisibles.size === 0) return;
    throw new ErreurApi(400, "commun.validation.invalide",
      [...this.illisibles].map((champ) => ({ champ, code: "commun.validation.format-invalide" })));
  }
}

function portionDe(saisie: SaisieBrouillon, lecteur: LecteurNombres): unknown {
  if (saisie.portion.trim() === "" && saisie.portionUniteId === "") return null;
  return { valeur: lecteur.lire(saisie.portion, "portion"), uniteId: texteOuNul(saisie.portionUniteId) };
}

function ingredientDe(ingredient: SaisieIngredient, lecteur: LecteurNombres): unknown {
  return { denreeId: texteOuNul(ingredient.denreeId), quantite: lecteur.lire(ingredient.quantite, "ingredients"),
    uniteId: texteOuNul(ingredient.uniteId), precision: texteOuNul(ingredient.precision),
    substituts: ingredient.substituts.map((substitut) => ({ denreeId: texteOuNul(substitut.denreeId),
      quantite: lecteur.lire(substitut.quantite, "ingredients"), uniteId: texteOuNul(substitut.uniteId) })) };
}

function listesDe(saisie: SaisieBrouillon, lecteur: LecteurNombres): Readonly<Record<string, unknown>> {
  return {
    ingredients: saisie.ingredients.map((ingredient) => ingredientDe(ingredient, lecteur)),
    etapes: saisie.etapes,
    ustensiles: saisie.ustensiles.map((ustensile) => ({ ustensileId: texteOuNul(ustensile.ustensileId),
      nombre: lecteur.lire(ustensile.nombre, "ustensiles") })),
  };
}

/** Corps du remplacement du brouillon ; lève une erreur de saisie (400) si un nombre est illisible. */
export function versDemandeBrouillon(saisie: SaisieBrouillon): unknown {
  const lecteur = new LecteurNombres();
  const demande = {
    portionsBase: lecteur.lire(saisie.portionsBase, "portionsBase"), portion: portionDe(saisie, lecteur),
    pertePreparation: lecteur.lire(saisie.pertePreparation, "pertePreparation"), perteCuisson: lecteur.lire(saisie.perteCuisson, "perteCuisson"),
    modeCuissonId: texteOuNul(saisie.modeCuissonId), tempsPreparation: lecteur.lire(saisie.tempsPreparation, "tempsPreparation"),
    tempsCuisson: lecteur.lire(saisie.tempsCuisson, "tempsCuisson"),
    temperatureCuisson: lecteur.lire(saisie.temperatureCuisson, "temperatureCuisson"), consigneMaintien: texteOuNul(saisie.consigneMaintien),
    temperatureMaintien: lecteur.lire(saisie.temperatureMaintien, "temperatureMaintien"),
    dureeMaintien: lecteur.lire(saisie.dureeMaintien, "dureeMaintien"), ...listesDe(saisie, lecteur),
  };
  lecteur.verifier();
  return demande;
}

/** Paramètres `substitution=rang:denrée` d'une lecture, par rang croissant (une clé de cache stable). */
export function versParametresSubstitution(substitutions: Substitutions): readonly string[] {
  return Object.entries(substitutions).map(([rang, denree]) => ({ rang: Number(rang), denree }))
    .sort((a, b) => a.rang - b.rang).map(({ rang, denree }) => `${String(rang)}:${denree}`);
}

export function versPhoto(dto: PhotoDto): Photo {
  return { id: dto.id, rang: dto.rang, texteRemplacement: dto.texteRemplacement, typeMedia: dto.typeMedia, largeur: dto.largeur,
    hauteur: dto.hauteur, octets: dto.octets, version: dto.version };
}
