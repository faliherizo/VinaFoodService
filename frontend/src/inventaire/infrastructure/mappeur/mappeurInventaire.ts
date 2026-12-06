import {
  ALERTES, NATURES, type AlerteDenree, type DernierComptage, type EtatPrise, type LigneBilan, type LignePrise, type Mouvement,
  type NatureMouvement, type PageListe, type ParametresInventaire, type PositionDenree, type Prise, type PriseResume, type Reference,
  type ReferencesInventaire, type SaisieAjustement, type SaisieComptage, type SaisieParametres, type SyntheseSite, type ValeurSite,
} from "../../domaine/modele/Inventaire";
import { nombreSaisi } from "../../domaine/regle/quantites";
import type {
  AjustementDemandeDto, ComptageDemandeDto, DernierComptageDto, LigneBilanDto, LignePriseDto, MouvementDto, PageDto,
  ParametresDemandeDto, ParametresInventaireDto, PositionDenreeDto, PriseDto, PriseResumeDto, ReferenceDto, ReferencesInventaireDto,
  SyntheseSiteDto, ValeurSiteDto,
} from "../dto/InventaireDto";

function versReference(dto: ReferenceDto): Reference {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {}, estEnVigueur: dto.estEnVigueur ?? true };
}

export function versReferences(dto: ReferencesInventaireDto): ReferencesInventaire {
  return { motifs: (dto.motifs ?? []).map(versReference), periodicites: (dto.periodicites ?? []).map(versReference),
    unites: (dto.unites ?? []).map(versReference) };
}

export function versParametres(dto: ParametresInventaireDto): ParametresInventaire {
  return { seuilEcart: dto.seuilEcart, comptageAveugle: dto.comptageAveugle, version: dto.version };
}

export function versDemandeParametres(saisie: SaisieParametres): ParametresDemandeDto {
  return { seuilEcart: nombreSaisi(saisie.seuilEcart), comptageAveugle: saisie.comptageAveugle };
}

export function versValeurSite(dto: ValeurSiteDto): ValeurSite {
  return { siteId: dto.siteId, code: dto.code, nom: dto.nom, valeur: dto.valeur, nombreDenrees: dto.nombreDenrees };
}

export function versSynthese(dto: SyntheseSiteDto): SyntheseSite {
  const enCours = dto.priseEnCours ?? null;
  return { siteId: dto.siteId, valeur: dto.valeur, nombreDenrees: dto.nombreDenrees, nombreNegatifs: dto.nombreNegatifs,
    nombreHorsSeuil: dto.nombreHorsSeuil, seuilEcart: dto.seuilEcart, dernierePrise: dto.dernierePrise ?? null,
    priseEnCours: enCours === null ? null : { ...enCours, commenceePar: enCours.commenceePar ?? null } };
}

function versDernierComptage(dto: DernierComptageDto | null | undefined): DernierComptage | null {
  if (dto == null) return null;
  return { quantite: dto.quantite, le: dto.le, ecart: dto.ecart, ecartPourcentage: dto.ecartPourcentage ?? null, estHorsSeuil: dto.estHorsSeuil };
}

function versAlerte(code: string | null | undefined): AlerteDenree | null {
  return ALERTES.find((alerte) => alerte === code) ?? null;
}

export function versPosition(dto: PositionDenreeDto): PositionDenree {
  return { denreeId: dto.denreeId, code: dto.code, nom: dto.nom, unitePrincipaleId: dto.unitePrincipaleId, theorique: dto.theorique,
    valeur: dto.valeur, coutUnitaire: dto.coutUnitaire, dernierComptage: versDernierComptage(dto.dernierComptage), alerte: versAlerte(dto.alerte) };
}

/** Une nature inconnue du client (ajoutée plus tard au serveur) s'écrit « autre », jamais en code brut. */
function versNature(code: string): NatureMouvement {
  return NATURES.find((nature) => nature === code) ?? "AUTRE";
}

export function versMouvement(dto: MouvementDto): Mouvement {
  return { id: dto.id, nature: versNature(dto.nature), denreeId: dto.denreeId, nomDenree: dto.nomDenree ?? null, quantite: dto.quantite,
    uniteId: dto.uniteId, coutUnitaire: dto.coutUnitaire, valeur: dto.valeur, motifId: dto.motifId ?? null,
    commentaire: dto.commentaire ?? null, origine: dto.origine ?? null, auteur: dto.auteur ?? null, survenuLe: dto.survenuLe };
}

export function versLigneBilan(dto: LigneBilanDto): LigneBilan {
  return { denreeId: dto.denreeId, code: dto.code, nom: dto.nom, unitePrincipaleId: dto.unitePrincipaleId, entrees: dto.entrees,
    utilisations: dto.utilisations, corrections: dto.corrections };
}

function versEtat(code: string): EtatPrise {
  return code === "TERMINEE" ? "TERMINEE" : "EN_COURS";
}

export function versPriseResume(dto: PriseResumeDto): PriseResume {
  return { id: dto.id, periodiciteId: dto.periodiciteId, etat: versEtat(dto.etat), commenceeLe: dto.commenceeLe,
    commenceePar: dto.commenceePar ?? null, termineeLe: dto.termineeLe ?? null, comptees: dto.comptees, aCompter: dto.aCompter };
}

export function versPrise(dto: PriseDto): Prise {
  return { ...versPriseResume(dto), siteId: dto.siteId, aConfirmer: dto.aConfirmer, comptageAveugle: dto.comptageAveugle,
    seuilEcart: dto.seuilEcart };
}

/** Unités de compte : l'unité principale d'abord, même si le serveur l'omet. */
export function versLignePrise(dto: LignePriseDto): LignePrise {
  const unites = dto.unites ?? [];
  return { denreeId: dto.denreeId, code: dto.code, nom: dto.nom, unitePrincipaleId: dto.unitePrincipaleId,
    unites: [dto.unitePrincipaleId, ...unites.filter((unite) => unite !== dto.unitePrincipaleId)], quantite: dto.quantite ?? null,
    aConfirmer: dto.aConfirmer, theorique: dto.theorique ?? null, ecart: dto.ecart ?? null, ecartPourcentage: dto.ecartPourcentage ?? null };
}

export function versPage<D, M>(dto: PageDto<D>, conversion: (element: D) => M): PageListe<M> {
  return { elements: dto.elements.map(conversion), page: dto.page, totalPages: dto.totalPages };
}

export function versDemandeAjustement(saisie: SaisieAjustement): AjustementDemandeDto {
  const commentaire = saisie.commentaire.trim();
  return { denreeId: saisie.denreeId, quantite: nombreSaisi(saisie.quantite), uniteId: saisie.uniteId, motifId: saisie.motifId,
    commentaire: commentaire === "" ? null : commentaire };
}

export function versDemandeComptage(saisie: SaisieComptage): ComptageDemandeDto {
  return { quantite: nombreSaisi(saisie.quantite), uniteId: saisie.uniteId, confirme: saisie.confirme };
}
