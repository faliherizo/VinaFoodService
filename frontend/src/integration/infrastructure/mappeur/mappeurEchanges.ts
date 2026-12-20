import type {
  AvisDetail, AvisLivraison, ConnecteurFournisseur, EcartAvis, Echange, EnvoiBon, ResultatTirage,
} from "../../domaine/modele/Echanges";
import type { AvisDetailDto, AvisLivraisonDto, ConnecteurDto, EchangeDto, EnvoiBonDto, ResultatEchangeDto } from "../dto/EchangesDto";

export function versConnecteur(dto: ConnecteurDto): ConnecteurFournisseur {
  const { reglage, sante } = dto;
  return { fournisseur: dto.fournisseur, fournisseurCode: dto.fournisseurCode, fournisseurNom: dto.fournisseurNom, version: dto.version,
    reglage: { protocole: reglage.protocole, adresse: reglage.adresse ?? null, secret: reglage.secret ?? null,
      capacites: [...reglage.capacites], frequenceHeures: reglage.frequenceHeures, actif: reglage.actif },
    sante: { dernierSucces: sante.dernierSucces ?? null, dernierEchec: sante.dernierEchec ?? null, dernierCode: sante.dernierCode ?? null,
      echecsConsecutifs: sante.echecsConsecutifs, ouvertJusqua: sante.ouvertJusqua ?? null, prochainTirage: sante.prochainTirage ?? null,
      quarantaine: sante.quarantaine } };
}

export function versEchange(dto: EchangeDto): Echange {
  return { ...dto, code: dto.code ?? null, reference: dto.reference ?? null };
}

export function versEnvoi(dto: EnvoiBonDto): EnvoiBon {
  return { id: dto.id, fournisseur: dto.fournisseur, numeroCommande: dto.numeroCommande, etat: dto.suivi.etat, essais: dto.suivi.essais,
    prochainEssai: dto.suivi.prochainEssai ?? null, dernierCode: dto.suivi.dernierCode ?? null, envoyeLe: dto.suivi.envoyeLe ?? null };
}

export function versAvis(dto: AvisLivraisonDto): AvisLivraison {
  return { id: dto.id, numero: dto.numero, fournisseur: dto.fournisseur, numeroCommande: dto.commande.numero, recuLe: dto.recuLe,
    lignes: dto.lignes };
}

type EcartDto = AvisDetailDto["ecarts"][number];

function versEcart(dto: EcartDto): EcartAvis {
  const commandee = dto.commandee ?? null;
  const annoncee = dto.annoncee ?? null;
  return { type: dto.type, difference: dto.difference ?? null,
    commandee: commandee === null ? null : { code: commandee.codeProduit, denree: commandee.denree, quantite: commandee.quantite },
    annoncee: annoncee === null ? null : { code: annoncee.codeProduit, quantite: annoncee.quantite } };
}

export function versDetail(dto: AvisDetailDto): AvisDetail {
  return { avis: versAvis(dto.avis), livraisonPrevue: dto.livraisonPrevue ?? null, conforme: dto.conforme,
    ecarts: dto.ecarts.map(versEcart) };
}

export function versResultat(dto: ResultatEchangeDto): ResultatTirage {
  const absentes = dto.absentes ?? [];
  return { type: dto.type, resultat: dto.resultat, code: dto.code ?? null, lignes: dto.liste?.lignes ?? null,
    enQuarantaine: dto.liste?.enQuarantaine ?? null, ...(absentes.length > 0 ? { absentes } : {}) };
}
