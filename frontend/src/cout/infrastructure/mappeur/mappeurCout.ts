import {
  INTERVALLES, type Bornes, type CauseSansCout, type CoutRecette, type FournisseurSite, type IntervalleCout, type LigneCout,
  type OffreRetenue, type PageListe, type Reference, type ReferencesCout, type SaisieBornes, type Site,
} from "../../domaine/modele/Cout";
import { montantSaisi } from "../../domaine/regle/montants";
import type {
  BornesDto, CoutRecetteDto, FournisseurSiteDto, LigneCoutDto, OffreRetenueDto, PageCoutsDto, ReferenceDto, ReferencesRecetteDto,
  SiteDto,
} from "../dto/CoutDto";

export function versSite(dto: SiteDto): Site {
  return { id: dto.id, code: dto.code, nom: dto.nom };
}

function versReference(dto: ReferenceDto): Reference {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {} };
}

export function versReferences(dto: ReferencesRecetteDto): ReferencesCout {
  return { typesPlat: (dto.typesPlat ?? []).map(versReference), unites: (dto.unites ?? []).map(versReference) };
}

export function versFournisseur(dto: FournisseurSiteDto): FournisseurSite {
  return { id: dto.id, nom: dto.nom ?? "" };
}

function versIntervalle(code: string | null | undefined): IntervalleCout | null {
  return INTERVALLES.find((intervalle) => intervalle === code) ?? null;
}

/** Une cause inconnue du client reste une ligne sans prix : jamais une ligne chiffrée à 0 $. */
function versCause(dto: LigneCoutDto): CauseSansCout | null {
  if (dto.cause === "SANS_CONVERSION") return "SANS_CONVERSION";
  return dto.cause === null || dto.cause === undefined ? null : "SANS_PRIX";
}

function versOffre(dto: OffreRetenueDto): OffreRetenue {
  return { fournisseur: dto.fournisseur ?? "", codeProduit: dto.codeProduit, format: dto.format ?? "", prix: dto.prix,
    coutUnitaire: dto.coutUnitaire };
}

function versLigne(dto: LigneCoutDto): LigneCout {
  return { rang: dto.rang, denreeId: dto.denreeId, denree: dto.denree ?? null, quantite: dto.quantite ?? null, uniteId: dto.uniteId ?? null,
    cout: dto.cout ?? null, cause: versCause(dto), offre: dto.offre === null || dto.offre === undefined ? null : versOffre(dto.offre) };
}

export function versCoutRecette(dto: CoutRecetteDto): CoutRecette {
  return { recetteId: dto.recetteId, nom: dto.nom, typePlatId: dto.typePlatId, version: dto.version, portions: dto.portions, cout: dto.cout,
    coutParPortion: dto.coutParPortion, estPartiel: dto.estPartiel, devise: dto.devise, intervalle: versIntervalle(dto.intervalle),
    lignes: (dto.lignes ?? []).map(versLigne) };
}

export function versPageCouts(dto: PageCoutsDto): PageListe<CoutRecette> {
  return { elements: dto.elements.map(versCoutRecette), page: dto.page, totalPages: Math.max(1, dto.totalPages) };
}

export function versBornes(dto: BornesDto): Bornes {
  return { typePlatId: dto.typePlatId, borneBasse: dto.borneBasse, borneHaute: dto.borneHaute, devise: dto.devise, version: dto.version };
}

export function versDemandeBornes(saisie: SaisieBornes): { readonly borneBasse: number | null; readonly borneHaute: number | null } {
  return { borneBasse: montantSaisi(saisie.borneBasse), borneHaute: montantSaisi(saisie.borneHaute) };
}
