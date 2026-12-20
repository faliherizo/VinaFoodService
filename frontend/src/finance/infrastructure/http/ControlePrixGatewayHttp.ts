import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { ControlePrixGateway } from "../../application/port/ControlePrixGateway";
import type {
  CommandeAFacturer, ControleHebdomadaire, Demande, DemandeCreee, DetailDemande, EtatDemande, FiltresControle, PageControle,
  ParametresControle, PieceJointe, ReferencesControle, ReponseFournisseur, SaisieDemande, SaisieFacture, SaisieParametresControle,
} from "../../domaine/modele/ControlePrix";
import type {
  CommandeAFacturerDto, ControleHebdomadaireDto, DemandeCreeeDto, DemandeDto, DetailDemandeDto, PageControleDto, ParametresControleDto,
  ReferencesControleDto,
} from "../dto/ControlePrixDto";
import {
  versControle, versCorpsDemande, versCorpsFacture, versCorpsParametres, versCorpsReponse, versDemande, versDemandeCreee, versDetailDemande, versParametresControle,
  versPageControle, versReferencesControle,
} from "../mappeur/mappeurControlePrix";

const FINANCE = "/api/v1/finance";
const CONTROLE = `${FINANCE}/controle-prix`;
const DEMANDES = `${FINANCE}/demandes`;
/** Taille des pages : celle des listes de l'interface. */
const TAILLE = "20";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function demande(id: string, action = ""): string {
  return `${DEMANDES}/${encodeURIComponent(id)}${action}`;
}

export class ControlePrixGatewayHttp implements ControlePrixGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<ReferencesControle> {
    return versReferencesControle(await this.http.lire<ReferencesControleDto>(`${CONTROLE}/references`));
  }

  async lireControle(filtres: FiltresControle, page: number): Promise<ControleHebdomadaire> {
    const parametres = requete({ semaine: filtres.semaine, fournisseurId: filtres.fournisseurId, ecartsSeulement: String(filtres.ecartsSeulement),
      page: String(page), taille: TAILLE });
    return versControle(await this.http.lire<ControleHebdomadaireDto>(`${CONTROLE}?${parametres}`));
  }

  async lireCommande(numero: string): Promise<CommandeAFacturer> {
    const dto = await this.http.lire<CommandeAFacturerDto>(`${CONTROLE}/commandes/${encodeURIComponent(numero.trim())}`);
    return { ...dto, articles: dto.articles.map((article) => ({ ...article })) };
  }

  async saisirFacture(saisie: SaisieFacture): Promise<{ readonly id: string }> {
    const cree = await this.http.envoyer<{ readonly id: string }>(`${FINANCE}/factures`, versCorpsFacture(saisie));
    return { id: cree.id };
  }

  async listerDemandes(etat: EtatDemande | "", page: number): Promise<PageControle<Demande>> {
    const parametres = requete({ etat, page: String(page), taille: TAILLE });
    return versPageControle(await this.http.lire<PageControleDto<DemandeDto>>(`${DEMANDES}?${parametres}`), versDemande);
  }

  async lireDemande(id: string): Promise<DetailDemande> {
    return versDetailDemande(await this.http.lire<DetailDemandeDto>(demande(id)));
  }

  async preparerDemande(saisie: SaisieDemande): Promise<DemandeCreee> {
    return versDemandeCreee(await this.http.envoyer<DemandeCreeeDto>(DEMANDES, versCorpsDemande(saisie)));
  }

  async emettre(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(demande(id, "/emission"), undefined, version);
  }

  async consignerReponse(id: string, reponse: ReponseFournisseur, version: number): Promise<void> {
    await this.http.envoyer<unknown>(demande(id, "/reponse"), versCorpsReponse(reponse), version);
  }

  async constaterReglement(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(demande(id, "/reglement"), undefined, version);
  }

  async lireParametres(): Promise<ParametresControle> {
    return versParametresControle(await this.http.lire<ParametresControleDto>(`${CONTROLE}/parametres`));
  }

  async remplacerParametres(saisie: SaisieParametresControle, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${CONTROLE}/parametres`, versCorpsParametres(saisie), version);
  }

  exporterControle(filtres: FiltresControle): Promise<FichierTelecharge> {
    const parametres = requete({ semaine: filtres.semaine, fournisseurId: filtres.fournisseurId, ecartsSeulement: String(filtres.ecartsSeulement) });
    return this.http.telecharger(`${CONTROLE}/export.csv?${parametres}`);
  }

  async listerPiecesJointes(demandeId: string): Promise<readonly PieceJointe[]> {
    return (await this.http.lire<readonly PieceJointe[]>(demande(demandeId, "/pieces-jointes"))).map((piece) => ({ ...piece }));
  }

  async joindrePiece(demandeId: string, fichier: File): Promise<void> {
    await this.http.deposer<unknown>(`${demande(demandeId, "/pieces-jointes")}?${requete({ nom: fichier.name })}`, fichier,
      fichier.type === "" ? "application/octet-stream" : fichier.type);
  }

  telechargerPiece(demandeId: string, pieceId: string): Promise<FichierTelecharge> {
    return this.http.telecharger(demande(demandeId, `/pieces-jointes/${encodeURIComponent(pieceId)}`));
  }
}
