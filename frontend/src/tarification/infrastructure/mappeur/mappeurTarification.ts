import type {
  Contrat, ContratDetail, LignePrix, ListePrix, ListePrixDetail, NouveauContrat, NouveauPrixConvenu, PageListe, References,
} from "../../domaine/modele/Tarification";
import type { ContratDto, LignePrixDto, ListePrixDto, PageDto, ReferencesDto } from "../dto/TarificationDto";

export function versReferences(dto: ReferencesDto): References {
  return { fournisseurs: dto.fournisseurs ?? [], sites: dto.sites ?? [], perimetre: dto.perimetre ?? "SITES" };
}

export function versPage<D, T>(dto: PageDto<D>, convertir: (element: D) => T): PageListe<T> {
  return { elements: dto.elements.map(convertir), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

export function versListe(dto: ListePrixDto): ListePrix {
  return { id: dto.id, fournisseurId: dto.fournisseurId, enVigueurLe: dto.enVigueurLe, finVigueur: dto.finVigueur ?? null,
    source: dto.source, etat: dto.etat, nombreLignes: dto.nombreLignes, enQuarantaine: dto.enQuarantaine, enErreur: dto.enErreur,
    chargeeLe: dto.chargeeLe };
}

export function versListeDetail(dto: ListePrixDto): ListePrixDetail {
  return { ...versListe(dto), version: dto.version ?? 0 };
}

export function versLigne(dto: LignePrixDto): LignePrix {
  return { numero: dto.numero, codeProduit: dto.codeProduit, prixSaisi: dto.prixSaisi, designation: dto.designation ?? null,
    format: dto.format ?? null, ancienPrix: dto.ancienPrix ?? null, prix: dto.prix ?? null, variation: dto.variation ?? null,
    statut: dto.statut, erreurs: (dto.erreurs ?? []).map((erreur) => ({ colonne: erreur.colonne ?? null, code: erreur.code })),
    motif: dto.motif ?? null };
}

export function versContrat(dto: ContratDto): Contrat {
  return { id: dto.id, fournisseurId: dto.fournisseurId, numero: dto.numero, debut: dto.debut, fin: dto.fin,
    siteIds: dto.siteIds ?? [], nombrePrixConvenus: dto.nombrePrixConvenus, etat: dto.etat };
}

export function versContratDetail(dto: ContratDto): ContratDetail {
  return { ...versContrat(dto), version: dto.version ?? 0, prixConvenus: dto.prixConvenus ?? [] };
}

/** Nombre saisi (virgule décimale admise) ; vide ou illisible : `null`, que le serveur refuse en nommant le champ. */
export function versNombre(saisie: string): number | null {
  const texte = saisie.trim().replace(",", ".");
  if (texte === "") return null;
  const nombre = Number(texte);
  return Number.isFinite(nombre) ? nombre : null;
}

export function versDemandeContrat(nouveau: NouveauContrat): unknown {
  return { fournisseurId: nouveau.fournisseurId === "" ? null : nouveau.fournisseurId, numero: nouveau.numero,
    debut: nouveau.debut === "" ? null : nouveau.debut, fin: nouveau.fin === "" ? null : nouveau.fin, siteIds: nouveau.siteIds };
}

export function versDemandePrixConvenu(saisie: NouveauPrixConvenu): unknown {
  return { codeProduit: saisie.codeProduit, prix: versNombre(saisie.prix), tolerance: versNombre(saisie.tolerance) };
}
