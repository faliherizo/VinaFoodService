import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { ApprovisionnementGateway } from "../../application/port/ApprovisionnementGateway";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, SaisieAvenant, Site, Unite,
} from "../../domaine/modele/Commande";
import type {
  BonLivraison, FiltresReceptions, LieuStockage, MotifRetour, Reception, ReceptionResume, SaisieConstat, Substitut,
} from "../../domaine/modele/Reception";
import { typePhoto } from "../../domaine/regle/receptions";
import type {
  AvenantEtabliDto, CanalDto, CommandeDetailDto, CommandePrepareeDto, FournisseurDto, LieuxReceptionDto, PageCommandesDto, PageReceptionsDto,
  ReceptionDetailDto, ReferencesReceptionDto, ReferencesRecetteDto, SiteDto, SubstitutsReceptionDto,
} from "../dto/ApprovisionnementDto";
import {
  versCanal, versCommande, versDemandePreparation, versFournisseur, versPageCommandes, versSite, versUnite,
} from "../mappeur/mappeurApprovisionnement";
import {
  versDemandeBon, versDemandeConstat, versLieuStockage, versMotifRetour, versPageReceptions, versReception, versSubstitut,
} from "../mappeur/mappeurReception";

const RACINE = "/api/v1/approvisionnement";
const COMMANDES = `${RACINE}/commandes`;
const RECEPTIONS = `${RACINE}/receptions`;
const TAILLE = 20;

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function commande(id: string): string {
  return `${COMMANDES}/${encodeURIComponent(id)}`;
}

function reception(commandeId: string): string {
  return `${commande(commandeId)}/reception`;
}

export class ApprovisionnementGatewayHttp implements ApprovisionnementGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSites(): Promise<readonly Site[]> {
    return (await this.http.lire<readonly SiteDto[]>("/api/v1/installations")).map(versSite);
  }

  async listerUnites(): Promise<readonly Unite[]> {
    return ((await this.http.lire<ReferencesRecetteDto>("/api/v1/recette/references")).unites ?? []).map(versUnite);
  }

  async listerFournisseurs(siteId: string, jour: string): Promise<readonly Fournisseur[]> {
    const parametres = requete({ jour });
    const chemin = `${RACINE}/sites/${encodeURIComponent(siteId)}/fournisseurs`;
    return (await this.http.lire<readonly FournisseurDto[]>(parametres === "" ? chemin : `${chemin}?${parametres}`)).map(versFournisseur);
  }

  async listerCommandes(filtres: FiltresCommandes, page: number): Promise<PageListe<CommandeResume>> {
    const parametres = requete({ siteId: filtres.siteId, fournisseurId: filtres.fournisseurId, statut: filtres.statut,
      page: String(page), taille: String(TAILLE) });
    return versPageCommandes(await this.http.lire<PageCommandesDto>(`${COMMANDES}?${parametres}`));
  }

  async preparerCommande(preparation: Preparation): Promise<string> {
    return (await this.http.envoyer<CommandePrepareeDto>(COMMANDES, versDemandePreparation(preparation))).id;
  }

  async lireCommande(id: string): Promise<Commande> {
    return versCommande(await this.http.lire<CommandeDetailDto>(commande(id)));
  }

  async modifierQuantite(id: string, denreeId: string, quantite: number, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${commande(id)}/lignes/${encodeURIComponent(denreeId)}`, { quantite }, version);
  }

  async soumettreCommande(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/soumission`, undefined, version);
  }

  async validerCommande(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/validation`, undefined, version);
  }

  async retournerCommande(id: string, commentaire: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/retour`, { commentaire }, version);
  }

  async confirmerCommande(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/confirmation`, undefined, version);
  }

  async annulerCommande(id: string, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/annulation`, { motif }, version);
  }

  async etablirAvenant(id: string, saisie: SaisieAvenant, version: number): Promise<number> {
    return (await this.http.envoyer<AvenantEtabliDto>(`${commande(id)}/avenants`, { motif: saisie.motif, lignes: saisie.lignes },
      version)).numero;
  }

  async renvoyerBon(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${commande(id)}/renvoi`, undefined, version);
  }

  telechargerBon(id: string, langue: string): Promise<FichierTelecharge> {
    return this.http.telecharger(`${commande(id)}/bon?${requete({ langue })}`);
  }

  async lireCanal(fournisseurId: string): Promise<Canal> {
    return versCanal(await this.http.lire<CanalDto>(`${RACINE}/fournisseurs/${encodeURIComponent(fournisseurId)}/canal`));
  }

  async reglerCanal(fournisseurId: string, courriel: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${RACINE}/fournisseurs/${encodeURIComponent(fournisseurId)}/canal`,
      { courriel: courriel === "" ? null : courriel }, version);
  }

  async listerReceptions(filtres: FiltresReceptions, page: number): Promise<PageListe<ReceptionResume>> {
    const parametres = requete({ siteId: filtres.siteId, fournisseurId: filtres.fournisseurId, page: String(page), taille: String(TAILLE) });
    return versPageReceptions(await this.http.lire<PageReceptionsDto>(`${RECEPTIONS}?${parametres}`));
  }

  async listerMotifsRetour(): Promise<readonly MotifRetour[]> {
    return ((await this.http.lire<ReferencesReceptionDto>(`${RECEPTIONS}/references`)).motifsRetour ?? []).map(versMotifRetour);
  }

  async lireReception(commandeId: string): Promise<Reception> {
    return versReception(await this.http.lire<ReceptionDetailDto>(reception(commandeId)));
  }

  async commencerReception(commandeId: string, bon: BonLivraison): Promise<void> {
    await this.http.envoyer<unknown>(reception(commandeId), versDemandeBon(bon));
  }

  async constaterArticle(commandeId: string, denreeId: string, saisie: SaisieConstat, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${reception(commandeId)}/lignes/${encodeURIComponent(denreeId)}`, versDemandeConstat(saisie), version);
  }

  async attesterReception(commandeId: string, version: number, reliquatAttendu: boolean): Promise<void> {
    await this.http.envoyer<unknown>(`${reception(commandeId)}/attestation`, { atteste: true, reliquatAttendu }, version);
  }

  async solderReliquat(commandeId: string, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${reception(commandeId)}/reliquat/solde`, { motif }, version);
  }

  async joindrePhotoConstat(commandeId: string, denreeId: string, fichier: Blob): Promise<void> {
    await this.http.deposer<unknown>(`${reception(commandeId)}/lignes/${encodeURIComponent(denreeId)}/photos`, fichier, typePhoto(fichier));
  }

  async lirePhotoConstat(commandeId: string, photoId: string): Promise<Blob> {
    return (await this.http.telecharger(`${reception(commandeId)}/photos/${encodeURIComponent(photoId)}/contenu`)).contenu;
  }

  async listerLieuxReception(commandeId: string): Promise<readonly LieuStockage[]> {
    return ((await this.http.lire<LieuxReceptionDto>(`${reception(commandeId)}/lieux`)).lieux ?? []).map(versLieuStockage);
  }

  async rechercherSubstituts(commandeId: string, recherche: string): Promise<readonly Substitut[]> {
    const chemin = `${reception(commandeId)}/substituts?${requete({ recherche: recherche.trim() })}`;
    return ((await this.http.lire<SubstitutsReceptionDto>(chemin)).substituts ?? []).map(versSubstitut);
  }
}
