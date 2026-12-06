import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { ApprovisionnementGateway } from "../../application/port/ApprovisionnementGateway";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, Site, Unite,
} from "../../domaine/modele/Commande";
import type {
  CanalDto, CommandeDetailDto, CommandePrepareeDto, FournisseurDto, PageCommandesDto, ReferencesRecetteDto, SiteDto,
} from "../dto/ApprovisionnementDto";
import {
  versCanal, versCommande, versDemandePreparation, versFournisseur, versPageCommandes, versSite, versUnite,
} from "../mappeur/mappeurApprovisionnement";

const RACINE = "/api/v1/approvisionnement";
const COMMANDES = `${RACINE}/commandes`;
const TAILLE = 20;

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function commande(id: string): string {
  return `${COMMANDES}/${encodeURIComponent(id)}`;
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
    const parametres = requete({ siteId: filtres.siteId, fournisseurId: filtres.fournisseurId, etat: filtres.etat, page: String(page),
      taille: String(TAILLE) });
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
}
