import type { Acte, PageListe } from "../../domaine/modele/Commande";
import type {
  ArticleReception, AvisReception, BonLivraison, Constat, ConstatAvis, LieuStockage, LivraisonPrecedente, MotifRetour,
  ProduitSubstitue, Reception, ReceptionResume, Remboursement, SaisieConstat, Substitut, Substitution,
} from "../../domaine/modele/Reception";
import { ecartAvis, ecartLivraison, etatReception, reliquatReception } from "../../domaine/regle/receptions";
import type {
  ActeDto, ArticleReceptionDto, AvisLivraisonReceptionDto, ConstatReceptionDto, EcartAvisDto, LieuStockageDto,
  LivraisonPrecedenteDto, MotifRetourDto, PageReceptionsDto, ProduitSubstitueDto, ReceptionDetailDto, ReceptionResumeDto,
  RemboursementReceptionDto, SubstitutDto, SubstitutionReceptionDto,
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

function versProduit(dto: ProduitSubstitueDto): ProduitSubstitue {
  return { denreeId: dto.denreeId, denree: dto.denree ?? "", articleId: dto.articleId, codeProduit: dto.codeProduit,
    format: dto.format ?? "", facteur: dto.facteur, uniteId: dto.uniteId, prixConvenu: dto.prixConvenu };
}

function versSubstitution(dto: SubstitutionReceptionDto): Substitution {
  const produit = dto.produit ?? null;
  const ecart = dto.ecart ?? null;
  return { description: dto.description, prix: dto.prix ?? null, estAcceptee: dto.estAcceptee,
    produit: produit === null ? null : versProduit(produit), ecart: ecart === null ? null : { ...ecart } };
}

function versConstat(dto: ConstatReceptionDto): Constat {
  const substitution = dto.substitution ?? null;
  return { quantiteLivree: dto.quantiteLivree, quantiteRetournee: dto.quantiteRetournee, quantiteAcceptee: dto.quantiteAcceptee,
    motifRetourId: dto.motifRetourId ?? null, substitution: substitution === null ? null : versSubstitution(substitution),
    peremptionLe: dto.peremptionLe ?? null, numeroLot: dto.numeroLot ?? null, lieuStockageId: dto.lieuStockageId ?? null,
    ecart: ecartLivraison(dto.ecart), saisie: { par: dto.saisie.par, le: dto.saisie.le } };
}

/** Un serveur antérieur à VF-91 ne rend ni la quantité d'origine (celle attendue), ni la restante, ni les photos. */
function versArticle(dto: ArticleReceptionDto): ArticleReception {
  return { denreeId: dto.denreeId, denree: dto.denree ?? "", uniteId: dto.uniteId, codeProduit: dto.codeProduit, format: dto.format ?? "",
    facteur: dto.facteur, commandee: dto.commandee, commandeeInitiale: dto.commandeeInitiale ?? dto.commandee, prix: dto.prix,
    restante: dto.restante ?? null, constat: dto.constat === null || dto.constat === undefined ? null : versConstat(dto.constat),
    photos: (dto.photos ?? []).map((photo) => ({ id: photo.id, typeMedia: photo.typeMedia, taille: photo.taille,
      deposeeLe: photo.deposeeLe })) };
}

function versLivraison(dto: LivraisonPrecedenteDto): LivraisonPrecedente {
  return { rang: dto.rang, numeroBonLivraison: dto.numeroBonLivraison, livreeLe: dto.livreeLe, attestee: versActe(dto.attestee) };
}

export function versLieuStockage(dto: LieuStockageDto): LieuStockage {
  return { id: dto.id, code: dto.code, nom: dto.nom ?? "" };
}

export function versSubstitut(dto: SubstitutDto): Substitut {
  return { articleId: dto.articleId, denreeId: dto.denreeId, denree: dto.denree ?? "", uniteId: dto.uniteId, codeProduit: dto.codeProduit,
    format: dto.format ?? "", facteur: dto.facteur, prix: dto.prix };
}

function versRemboursement(dto: RemboursementReceptionDto): Remboursement {
  return { numero: dto.numero, montant: dto.montant, emiseLe: dto.emiseLe, retours: (dto.retours ?? []).map((retour) => ({
    denreeId: retour.denreeId, denree: retour.denree ?? "", motifRetourId: retour.motifRetourId, quantite: retour.quantite,
    prix: retour.prix, montant: retour.montant })) };
}

function versConstatAvis(dto: EcartAvisDto): ConstatAvis {
  const commandee = dto.commandee ?? null;
  const annoncee = dto.annoncee ?? null;
  return { type: ecartAvis(dto.type),
    commandee: commandee === null ? null : { codeProduit: commandee.codeProduit, denree: commandee.denree ?? "", quantite: commandee.quantite },
    annoncee: annoncee === null ? null : { codeProduit: annoncee.codeProduit, quantite: annoncee.quantite, lot: annoncee.lot ?? null,
      peremptionLe: annoncee.peremption ?? null } };
}

function versAvis(dto: AvisLivraisonReceptionDto | null | undefined): AvisReception | null {
  if (dto === null || dto === undefined) return null;
  return { numero: dto.numero, recuLe: dto.recuLe, livraisonPrevue: dto.livraisonPrevue ?? null, estConforme: dto.conforme,
    constats: (dto.ecarts ?? []).map(versConstatAvis) };
}

/** Un serveur antérieur à VF-91 ne rend ni le rang (1), ni le reliquat (aucun), ni le solde, ni les livraisons précédentes. */
function versLivraisons(dto: ReceptionDetailDto): Pick<Reception, "rang" | "reliquat" | "soldeReliquat" | "livraisonsPrecedentes"> {
  const solde = dto.soldeReliquat ?? null;
  return { rang: dto.rang ?? 1, reliquat: reliquatReception(dto.reliquat ?? "AUCUN"),
    soldeReliquat: solde === null ? null : { motif: solde.motif, par: solde.par, le: solde.le },
    livraisonsPrecedentes: (dto.livraisonsPrecedentes ?? []).map(versLivraison) };
}

export function versReception(dto: ReceptionDetailDto): Reception {
  const remboursement = dto.remboursement ?? null;
  return { commande: versCommandeResume(dto.commande), etat: etatReception(dto.etat), version: dto.version, ...versLivraisons(dto),
    numeroBonLivraison: dto.numeroBonLivraison ?? null, livreeLe: dto.livreeLe ?? null, commencee: versActe(dto.commencee),
    attestee: versActe(dto.attestee), articles: (dto.articles ?? []).map(versArticle), montantRetours: dto.montantRetours,
    remboursement: remboursement === null ? null : versRemboursement(remboursement), avis: versAvis(dto.avisLivraison) };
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
      : { description: vide(substitution.description), prix: substitution.prix, estAcceptee: substitution.estAcceptee,
        denreeId: substitution.produit?.denreeId ?? null, articleId: substitution.produit?.articleId ?? null },
    peremptionLe: vide(saisie.peremptionLe), numeroLot: vide(saisie.numeroLot), lieuStockageId: vide(saisie.lieuStockageId) };
}
