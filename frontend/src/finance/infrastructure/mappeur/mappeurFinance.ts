import type {
  DetailTransfert, EtatTransfert, NatureTransfert, PageListe, ReferencesFinance, SaisieReception, SaisieTransfert, Transfert, TransfertCree,
} from "../../domaine/modele/Finance";
import type { PageDto, ReferencesFinanceDto, TransfertCreeDto, TransfertDetailDto, TransfertDto } from "../dto/FinanceDto";

/** Un nombre saisi vide est envoyé `null` ; la virgule décimale est acceptée ; sinon tel quel, le serveur le contrôle. */
export function nombreSaisi(saisie: string): number | null {
  return saisie.trim() === "" ? null : Number(saisie.trim().replace(",", "."));
}

function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie.trim();
}

export function versReferences(dto: ReferencesFinanceDto): ReferencesFinance {
  return { typesCharge: dto.typesCharge, unites: dto.unites, sites: dto.sites, seuilApprobation: dto.seuilApprobation,
    cataloguesManquants: dto.cataloguesManquants };
}

export function versTransfert(dto: TransfertDto): Transfert {
  return { ...dto, nature: dto.nature as NatureTransfert, etat: dto.etat as EtatTransfert, contenu: { ...dto.contenu } };
}

export function versDetail(dto: TransfertDetailDto): DetailTransfert {
  return { transfert: versTransfert(dto.transfert), lignes: dto.lignes.map((ligne) => ({ ...ligne })), actes: { ...dto.actes },
    chargeInterne: dto.chargeInterne, version: dto.version };
}

export function versCree(dto: TransfertCreeDto): TransfertCree {
  return { id: dto.id, numero: dto.numero, etat: dto.etat as EtatTransfert };
}

export function versPage<D, M>(dto: PageDto<D>, conversion: (element: D) => M): PageListe<M> {
  return { elements: dto.elements.map(conversion), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

export function versDemandeTransfert(saisie: SaisieTransfert): unknown {
  return { nature: saisie.nature, siteEmetteurId: texteOuNull(saisie.siteEmetteurId), siteBeneficiaireId: texteOuNull(saisie.siteBeneficiaireId),
    typeChargeId: texteOuNull(saisie.typeChargeId),
    lignes: saisie.lignes.map((ligne) => ({ objetId: texteOuNull(ligne.objetId), quantite: nombreSaisi(ligne.quantite) })) };
}

export function versDemandeReception(saisie: SaisieReception): unknown {
  return { lignes: saisie.quantitesRecues.map((quantite) => ({ quantiteRecue: nombreSaisi(quantite) })), motif: texteOuNull(saisie.motif) };
}
