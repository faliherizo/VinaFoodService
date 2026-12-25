import type {
  Acte, Avenant, Canal, Commande, CommandeResume, Confirmation, Fournisseur, LigneCommande, PageListe, Preparation, Site, Unite,
} from "../../domaine/modele/Commande";
import { canalEnvoi, etatCommande, statutCommande } from "../../domaine/regle/commandes";
import type {
  ActeDto, AvenantDto, CanalDto, CommandeDetailDto, CommandeDto, FournisseurDto, LigneCommandeDto, PageCommandesDto, ReferenceDto,
  SiteDto,
} from "../dto/ApprovisionnementDto";

export function versSite(dto: SiteDto): Site {
  return { id: dto.id, code: dto.code, nom: dto.nom };
}

export function versUnite(dto: ReferenceDto): Unite {
  return { id: dto.id, code: dto.code, libelles: dto.libelles ?? {} };
}

export function versFournisseur(dto: FournisseurDto): Fournisseur {
  return { id: dto.id, nom: dto.nom ?? "" };
}

export function versCommandeResume(dto: CommandeDto): CommandeResume {
  return { id: dto.id, numero: dto.numero, siteId: dto.siteId, site: dto.site ?? "", fournisseurId: dto.fournisseurId,
    fournisseur: dto.fournisseur ?? "", livraisonLe: dto.livraisonLe, etat: etatCommande(dto.etat),
    statut: statutCommande(dto.statut ?? dto.etat), montant: dto.montant, lignes: dto.lignes };
}

export function versPageCommandes(dto: PageCommandesDto): PageListe<CommandeResume> {
  return { elements: dto.elements.map(versCommandeResume), page: dto.page, totalPages: dto.totalPages };
}

function versActe(dto: ActeDto | null | undefined): Acte | null {
  return dto === null || dto === undefined ? null : { par: dto.par, le: dto.le };
}

function versLigne(dto: LigneCommandeDto): LigneCommande {
  return { denreeId: dto.denreeId, denree: dto.denree ?? "", uniteId: dto.uniteId, codeProduit: dto.codeProduit,
    format: dto.format ?? "", facteur: dto.facteur, besoinMenus: dto.besoinMenus, stock: dto.stock, enAttente: dto.enAttente,
    net: dto.net, proposee: dto.proposee, quantite: dto.quantite, prix: dto.prix, montant: dto.montant };
}

export function versCommande(dto: CommandeDetailDto): Commande {
  return { ...versCommandeResume(dto.commande), du: dto.du, au: dto.au, version: dto.version,
    preparation: { par: dto.preparation.par, le: dto.preparation.le }, soumission: versActe(dto.soumission),
    decision: versActe(dto.decision), commentaire: dto.commentaire ?? null, envoyeeLe: dto.envoyeeLe ?? null,
    lignesCommandees: (dto.lignes ?? []).map(versLigne), avenant: dto.avenant ?? 0,
    confirmation: versConfirmation(dto.confirmation ?? null),
    annulation: dto.annulation === null || dto.annulation === undefined ? null
      : { motif: dto.annulation.motif, par: dto.annulation.par, le: dto.annulation.le },
    echecsEnvoi: (dto.echecsEnvoi ?? []).map((echec) => ({ canal: canalEnvoi(echec.canal), le: echec.le })),
    avenants: (dto.avenants ?? []).map(versAvenant) };
}

function versConfirmation(dto: NonNullable<CommandeDetailDto["confirmation"]> | null): Confirmation | null {
  return dto === null ? null : { origine: dto.origine === "FOURNISSEUR" ? "FOURNISSEUR" : "INTERNE", par: dto.par, le: dto.le };
}

function versAvenant(dto: AvenantDto): Avenant {
  return { numero: dto.numero, motif: dto.motif, par: dto.par, le: dto.le, lignes: (dto.lignes ?? []).map((ligne) => ({
    denreeId: ligne.denreeId, denree: ligne.denree ?? "", avant: ligne.avant, apres: ligne.apres })) };
}

export function versDemandePreparation(preparation: Preparation): Record<string, string | null> {
  const valeur = (texte: string) => (texte === "" ? null : texte);
  return { siteId: valeur(preparation.siteId), fournisseurId: valeur(preparation.fournisseurId), du: valeur(preparation.du),
    au: valeur(preparation.au), livraisonLe: valeur(preparation.livraisonLe) };
}

export function versCanal(dto: CanalDto): Canal {
  return { courriel: dto.courriel ?? "", version: dto.version };
}
