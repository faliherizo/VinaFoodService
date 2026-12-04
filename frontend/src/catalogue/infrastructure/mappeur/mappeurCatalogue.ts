import type {
  Denree, DenreeResume, ModificationDenree, NouvelArticle, NouvelleDenree, PageListe, References, SaisieConversion,
  SaisieValeursNutritives, ValeursNutritives,
} from "../../domaine/modele/Denree";
import type { DenreeDto, DenreeResumeDto, PageDenreesDto, ReferencesDto, ValeursNutritivesDto } from "../dto/CatalogueDto";

/** Des listes absentes du JSON deviennent des listes vides (aucun catalogue désigné). */
export function versReferences(dto: ReferencesDto): References {
  return { categories: [...(dto.categories ?? [])], unites: [...(dto.unites ?? [])], allergenes: [...(dto.allergenes ?? [])],
    fournisseurs: [...(dto.fournisseurs ?? [])] };
}

export function versDenreeResume(dto: DenreeResumeDto): DenreeResume {
  return { id: dto.id, code: dto.code, nom: dto.nom, categorieId: dto.categorieId, unitePrincipaleId: dto.unitePrincipaleId,
    nombreFournisseurs: dto.nombreFournisseurs, allergenes: [...(dto.allergenes ?? [])], estActive: dto.estActive };
}

export function versPageDenrees(dto: PageDenreesDto): PageListe<DenreeResume> {
  return { elements: dto.elements.map(versDenreeResume), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

function versValeursNutritives(dto: ValeursNutritivesDto): ValeursNutritives {
  return { base: dto.base, portion: dto.portion ?? null, source: dto.source ?? null, reference: dto.reference,
    nutriments: (dto.nutriments ?? []).map((valeur) => ({ nutriment: valeur.nutriment, quantite: valeur.quantite, unite: valeur.unite,
      pourcentageValeurQuotidienne: valeur.pourcentageValeurQuotidienne ?? null })) };
}

export function versDenree(dto: DenreeDto): Denree {
  return { id: dto.id, code: dto.code, nom: dto.nom, categorieId: dto.categorieId, unitePrincipaleId: dto.unitePrincipaleId,
    estActive: dto.estActive, version: dto.version, allergenes: [...(dto.allergenes ?? [])],
    valeursNutritives: dto.valeursNutritives == null ? null : versValeursNutritives(dto.valeursNutritives),
    conversions: [...(dto.conversions ?? [])], articles: [...(dto.articles ?? [])] };
}

/** Un nombre saisi vide est envoyé `null` (le serveur le refuse par champ) ; sinon tel quel, sans troncature. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie.replace(",", "."));
}

/** Un choix vide est envoyé `null` : le serveur nomme le champ à corriger. */
function choix(valeur: string): string | null {
  return valeur === "" ? null : valeur;
}

export function versDemandeDenree(nouvelle: NouvelleDenree): Record<string, string | null> {
  return { code: nouvelle.code, nom: nouvelle.nom, categorieId: choix(nouvelle.categorieId), unitePrincipaleId: choix(nouvelle.unitePrincipaleId) };
}

export function versDemandeModification(modification: ModificationDenree): Record<string, unknown> {
  return { code: modification.code, nom: modification.nom, categorieId: choix(modification.categorieId), allergenes: modification.allergenes };
}

/** Portion envoyée seulement pour une base « par portion » ; un nutriment laissé vide n'est pas déclaré. */
export function versDemandeValeursNutritives(saisie: SaisieValeursNutritives): Record<string, unknown> {
  const portion = saisie.base === "PORTION" ? { valeur: nombreSaisi(saisie.portionValeur), uniteId: choix(saisie.portionUniteId) } : null;
  return { base: choix(saisie.base), portion, source: saisie.source.trim() === "" ? null : saisie.source,
    nutriments: saisie.nutriments.filter((valeur) => valeur.quantite.trim() !== "")
      .map((valeur) => ({ nutriment: valeur.nutriment, quantite: nombreSaisi(valeur.quantite) })) };
}

export function versDemandeConversions(conversions: readonly SaisieConversion[]): Record<string, unknown> {
  return { conversions: conversions.map((conversion) => ({ uniteId: choix(conversion.uniteId), facteur: nombreSaisi(conversion.facteur) })) };
}

export function versDemandeArticle(article: NouvelArticle): Record<string, unknown> {
  return { fournisseurId: choix(article.fournisseurId), codeProduit: article.codeProduit, format: article.format,
    uniteCommandeId: choix(article.uniteCommandeId), facteur: nombreSaisi(article.facteur) };
}
