import type { Acte, PageListe } from "../../domaine/modele/Commande";
import type {
  ArticleReception, BonLivraison, Constat, MotifRetour, Reception, ReceptionResume, Remboursement, SaisieConstat,
} from "../../domaine/modele/Reception";
import { ecartLivraison, etatReception } from "../../domaine/regle/receptions";
import type {
  ActeDto, ArticleReceptionDto, ConstatReceptionDto, MotifRetourDto, PageReceptionsDto, ReceptionDetailDto, ReceptionResumeDto,
  RemboursementReceptionDto,
} from "../dto/ApprovisionnementDto";
import { versCommandeResume } from "./mappeurApprovisionnement";

function versActe(dto: ActeDto | null | undefined): Acte | null {
  return dto === null || dto === undefined ? null : { par: dto.par, le: dto.le };
}

export function versReceptionResume(dto: ReceptionResumeDto): ReceptionResume {
  return { commande: versCommandeResume(dto.commande), etat: etatReception(dto.etatReception) };
}

export function versPageReceptions(dto: PageReceptionsDto): PageListe<ReceptionResume> {
  return { elements: dto.elements.map(versReceptionResume), page: dto.page, totalPages: dto.totalPages };
}

export function versMotifRetour(dto: MotifRetourDto): MotifRetour {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {}, estEnVigueur: dto.estEnVigueur };
}

function versConstat(dto: ConstatReceptionDto): Constat {
  const substitution = dto.substitution ?? null;
  return { quantiteLivree: dto.quantiteLivree, quantiteRetournee: dto.quantiteRetournee, quantiteAcceptee: dto.quantiteAcceptee,
    motifRetourId: dto.motifRetourId ?? null, substitution: substitution === null ? null
      : { description: substitution.description, prix: substitution.prix ?? null, estAcceptee: substitution.estAcceptee },
    peremptionLe: dto.peremptionLe ?? null, ecart: ecartLivraison(dto.ecart), saisie: { par: dto.saisie.par, le: dto.saisie.le } };
}

function versArticle(dto: ArticleReceptionDto): ArticleReception {
  return { denreeId: dto.denreeId, denree: dto.denree ?? "", uniteId: dto.uniteId, codeProduit: dto.codeProduit, format: dto.format ?? "",
    facteur: dto.facteur, commandee: dto.commandee, prix: dto.prix,
    constat: dto.constat === null || dto.constat === undefined ? null : versConstat(dto.constat) };
}

function versRemboursement(dto: RemboursementReceptionDto): Remboursement {
  return { numero: dto.numero, montant: dto.montant, emiseLe: dto.emiseLe, retours: (dto.retours ?? []).map((retour) => ({
    denreeId: retour.denreeId, denree: retour.denree ?? "", motifRetourId: retour.motifRetourId, quantite: retour.quantite,
    prix: retour.prix, montant: retour.montant })) };
}

export function versReception(dto: ReceptionDetailDto): Reception {
  const remboursement = dto.remboursement ?? null;
  return { commande: versCommandeResume(dto.commande), etat: etatReception(dto.etat), version: dto.version,
    numeroBonLivraison: dto.numeroBonLivraison ?? null, livreeLe: dto.livreeLe ?? null, commencee: versActe(dto.commencee),
    attestee: versActe(dto.attestee), articles: (dto.articles ?? []).map(versArticle), montantRetours: dto.montantRetours,
    remboursement: remboursement === null ? null : versRemboursement(remboursement) };
}

function vide(texte: string): string | null {
  return texte.trim() === "" ? null : texte.trim();
}

export function versDemandeBon(bon: BonLivraison): Record<string, string | null> {
  return { numeroBonLivraison: vide(bon.numeroBonLivraison), livreeLe: vide(bon.livreeLe) };
}

/** Une saisie conforme n'envoie ni motif ni quantité retournée ; les champs vides sont envoyés absents. */
export function versDemandeConstat(saisie: SaisieConstat): Record<string, unknown> {
  const substitution = saisie.substitution;
  return { quantiteLivree: saisie.quantiteLivree, estConforme: saisie.estConforme,
    motifRetourId: saisie.estConforme ? null : vide(saisie.motifRetourId),
    quantiteRetournee: saisie.estConforme ? null : saisie.quantiteRetournee,
    substitution: substitution === null ? null
      : { description: vide(substitution.description), prix: substitution.prix, estAcceptee: substitution.estAcceptee },
    peremptionLe: vide(saisie.peremptionLe) };
}
