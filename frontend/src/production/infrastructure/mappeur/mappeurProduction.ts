import type {
  CorrectionPerte, Denree, EtatProduction, JourneeProduction, LigneProduction, Lieu, NatureObjetPerte, NouveauSurplus, NouvellePerte,
  PageListe, ParametresProduction, Perte, Reference, ReferencesProduction, ReglageProduction, SaisieProductionRepas, Site, Surplus,
} from "../../domaine/modele/Production";
import type {
  DenreeDto, JourneeProductionDto, LieuDto, LigneProductionDto, PageDto, ParametresProductionDto, PerteDto, ReferenceDto,
  ReferencesProductionDto, SiteDto, SurplusDto,
} from "../dto/ProductionDto";

type Demande = Record<string, string | number | boolean | null>;

/** Un texte vide est envoyé `null` : le serveur nomme le champ à corriger. */
function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie.trim();
}

/** Un nombre saisi vide est envoyé `null` ; la virgule décimale est acceptée ; sinon tel quel, sans troncature. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie.trim().replace(",", "."));
}

export function versSite(dto: SiteDto): Site {
  return { id: dto.id, code: dto.code, nom: dto.nom, estActif: dto.estActive };
}

function versReference(dto: ReferenceDto): Reference {
  return { id: dto.id, code: dto.code, libelles: { ...(dto.libelles ?? {}) }, estEnVigueur: dto.enVigueur };
}

function versLieu(dto: LieuDto): Lieu {
  return { id: dto.id, code: dto.code, nom: dto.nom, typeId: dto.typeId ?? null };
}

/** Un rôle non désigné rend une liste vide (ou absente) : jamais d'erreur. */
export function versReferences(dto: ReferencesProductionDto): ReferencesProduction {
  return { typesRepas: (dto.typesRepas ?? []).map(versReference), categoriesPerte: (dto.categoriesPerte ?? []).map(versReference),
    causesPerte: (dto.causesPerte ?? []).map(versReference), unites: (dto.unites ?? []).map(versReference),
    lieux: (dto.lieux ?? []).map(versLieu), cataloguesManquants: [...(dto.cataloguesManquants ?? [])] };
}

export function versPage<D, M>(dto: PageDto<D>, conversion: (element: D) => M): PageListe<M> {
  return { elements: (dto.elements ?? []).map(conversion), page: dto.page, totalPages: dto.totalPages };
}

export function versDenree(dto: DenreeDto): Denree {
  return { id: dto.id, nom: dto.nom, unitePrincipaleId: dto.unitePrincipaleId };
}

function versLigne(dto: LigneProductionDto): LigneProduction {
  return { id: dto.id, typeRepasId: dto.typeRepasId, recetteId: dto.recetteId, nomMets: dto.nomMets, planifiee: dto.planifiee,
    produite: dto.produite ?? null, servie: dto.servie ?? null, ecartPourcentage: dto.ecartPourcentage ?? null,
    motifEcart: dto.motifEcart ?? null, etat: dto.etat as EtatProduction, saisiePar: dto.saisiePar, saisieLe: dto.saisieLe };
}

export function versJournee(dto: JourneeProductionDto): JourneeProduction {
  return { siteId: dto.siteId, jour: dto.jour, seuilEcartPourcentage: dto.seuilEcartPourcentage,
    productions: (dto.productions ?? []).map(versLigne) };
}

export function versSurplus(dto: SurplusDto): Surplus {
  return { id: dto.id, jour: dto.jour, typeRepasId: dto.typeRepasId, recetteId: dto.recetteId, nomMets: dto.nomMets,
    portions: dto.portions, utiliserAuPlusTard: dto.utiliserAuPlusTard, lieuId: dto.lieuId, nomLieu: dto.nomLieu ?? null,
    reemploi: dto.reemploi };
}

export function versPerte(dto: PerteDto): Perte {
  return { id: dto.id, jour: dto.jour, typeRepasId: dto.typeRepasId ?? null,
    objet: { nature: dto.objet.nature as NatureObjetPerte, id: dto.objet.id, nom: dto.objet.nom }, quantite: dto.quantite,
    uniteId: dto.uniteId ?? null, categorieId: dto.categorieId, causeId: dto.causeId, lieuId: dto.lieuId ?? null,
    commentaire: dto.commentaire ?? null, valeur: dto.valeur ?? null, valeurPartielle: dto.valeurPartielle === true,
    depassementConfirme: dto.depassementConfirme === true, correction: dto.correction ?? null, saisieLe: dto.saisieLe };
}

export function versParametres(dto: ParametresProductionDto): ParametresProduction {
  return { seuilEcartPourcentage: dto.seuilEcartPourcentage, dureeConservationSurplusJours: dto.dureeConservationSurplusJours,
    version: dto.version };
}

/** Lignes d'un repas : quantités facultatives et motif vide envoyés `null`. */
export function versDemandeProduction(saisie: SaisieProductionRepas): Record<string, unknown> {
  return { siteId: texteOuNull(saisie.siteId), jour: texteOuNull(saisie.jour), typeRepasId: texteOuNull(saisie.typeRepasId),
    lignes: saisie.lignes.map((ligne) => ({ recetteId: ligne.recetteId, planifiee: nombreSaisi(ligne.planifiee),
      produite: nombreSaisi(ligne.produite), servie: nombreSaisi(ligne.servie), motifEcart: texteOuNull(ligne.motifEcart) })) };
}

/** Sans date limite saisie, le serveur applique la durée de conservation du tenant. */
export function versDemandeSurplus(nouveau: NouveauSurplus): Demande {
  return { siteId: texteOuNull(nouveau.siteId), jour: texteOuNull(nouveau.jour), typeRepasId: texteOuNull(nouveau.typeRepasId),
    recetteId: texteOuNull(nouveau.recetteId), portions: nombreSaisi(nouveau.portions),
    utiliserAuPlusTard: texteOuNull(nouveau.utiliserAuPlusTard), lieuId: texteOuNull(nouveau.lieuId) };
}

export function versDemandePerte(nouvelle: NouvellePerte): Record<string, unknown> {
  return { siteId: texteOuNull(nouvelle.siteId), jour: texteOuNull(nouvelle.jour), typeRepasId: texteOuNull(nouvelle.typeRepasId),
    objet: { nature: texteOuNull(nouvelle.nature), id: texteOuNull(nouvelle.objetId) }, quantite: nombreSaisi(nouvelle.quantite),
    categorieId: texteOuNull(nouvelle.categorieId), causeId: texteOuNull(nouvelle.causeId), lieuId: texteOuNull(nouvelle.lieuId),
    commentaire: texteOuNull(nouvelle.commentaire), confirmerDepassement: nouvelle.confirmerDepassement };
}

export function versDemandeCorrection(correction: CorrectionPerte): Demande {
  return { quantite: nombreSaisi(correction.quantite), categorieId: texteOuNull(correction.categorieId),
    causeId: texteOuNull(correction.causeId), motif: texteOuNull(correction.motif),
    confirmerDepassement: correction.confirmerDepassement };
}

export function versDemandeParametres(reglage: ReglageProduction): Demande {
  return { seuilEcartPourcentage: nombreSaisi(reglage.seuilEcartPourcentage),
    dureeConservationSurplusJours: nombreSaisi(reglage.dureeConservationSurplusJours) };
}
