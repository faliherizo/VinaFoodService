import type {
  CanalReponse, ControleHebdomadaire, Demande, DemandeCreee, DetailDemande, EtatDemande, LigneControlee, NatureDemande, PageControle,
  ParametresControle, PerimetreControle, ReferencesControle, ReponseDemandes, ReponseFournisseur, SaisieDemande, SaisieFacture,
  SaisieParametresControle, SourcePrix, StatutLigneControlee,
} from "../../domaine/modele/ControlePrix";
import type {
  ControleHebdomadaireDto, DemandeCreeeDto, DemandeDto, DetailDemandeDto, LigneControleeDto, PageControleDto, ParametresControleDto,
  ReferencesControleDto,
} from "../dto/ControlePrixDto";
import { nombreSaisi } from "./mappeurFinance";

function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie.trim();
}

export function versReferencesControle(dto: ReferencesControleDto): ReferencesControle {
  return { perimetre: dto.perimetre as PerimetreControle, fournisseurs: dto.fournisseurs, sites: dto.sites, semaineCourante: dto.semaineCourante,
    parametres: { ...dto.parametres } };
}

export function versLigneControlee(dto: LigneControleeDto): LigneControlee {
  return { ...dto, sourcePrix: dto.sourcePrix as SourcePrix | null, statut: dto.statut as StatutLigneControlee,
    suite: dto.suite as NatureDemande | null,
    demande: dto.demande === null ? null : { ...dto.demande, nature: dto.demande.nature as NatureDemande, etat: dto.demande.etat as EtatDemande } };
}

export function versPageControle<D, M>(dto: PageControleDto<D>, conversion: (element: D) => M): PageControle<M> {
  return { elements: dto.elements.map(conversion), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

export function versControle(dto: ControleHebdomadaireDto): ControleHebdomadaire {
  return { semaine: dto.semaine, du: dto.du, au: dto.au, indicateurs: { ...dto.indicateurs }, lignes: versPageControle(dto.lignes, versLigneControlee) };
}

export function versDemande(dto: DemandeDto): Demande {
  return { ...dto, nature: dto.nature as NatureDemande, etat: dto.etat as EtatDemande };
}

export function versDetailDemande(dto: DetailDemandeDto): DetailDemande {
  return { demande: versDemande(dto.demande), motif: dto.motif,
    lignes: dto.lignes.map((ligne) => ({ ...ligne, facteurs: { ...ligne.facteurs, sourcePrix: ligne.facteurs.sourcePrix as SourcePrix | null } })),
    actes: { ...dto.actes, reponse: dto.actes.reponse === null ? null : { ...dto.actes.reponse, canal: dto.actes.reponse.canal as CanalReponse } } };
}

export function versParametresControle(dto: ParametresControleDto): ParametresControle {
  return { ...dto, reponseDemandes: dto.reponseDemandes as ReponseDemandes };
}

export function versDemandeCreee(dto: DemandeCreeeDto): DemandeCreee {
  return { ...dto, nature: dto.nature as NatureDemande };
}

export function versCorpsFacture(saisie: SaisieFacture): unknown {
  return { numero: texteOuNull(saisie.numero), dateFacture: texteOuNull(saisie.dateFacture), commandeNumero: texteOuNull(saisie.commandeNumero),
    devise: texteOuNull(saisie.devise), lignes: saisie.lignes.map((ligne) => ({ denreeId: ligne.denreeId,
      quantiteFacturee: nombreSaisi(ligne.quantiteFacturee), prixFacture: nombreSaisi(ligne.prixFacture) })) };
}

export function versCorpsDemande(saisie: SaisieDemande): unknown {
  return { factureId: saisie.factureId, denreeIds: saisie.denreeIds, motif: texteOuNull(saisie.motif) };
}

export function versCorpsReponse(reponse: ReponseFournisseur): unknown {
  return { acceptee: reponse.acceptee, motif: texteOuNull(reponse.motif), montantAccepte: nombreSaisi(reponse.montantAccepte ?? "") };
}

export function versCorpsParametres(saisie: SaisieParametresControle): unknown {
  return { tolerancePourcentage: nombreSaisi(saisie.tolerancePourcentage), toleranceMontant: nombreSaisi(saisie.toleranceMontant),
    seuilDoubleControle: nombreSaisi(saisie.seuilDoubleControle), reponseDemandes: saisie.reponseDemandes };
}
