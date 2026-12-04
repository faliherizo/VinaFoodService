import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { PlateformeGateway } from "../../application/port/PlateformeGateway";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";
import { parametresReleves } from "./LicencesGatewayHttp";
import type { Abonnement, FournisseurIdentiteTenant, ContenuOffre, ContenuTaxe, Destruction, FormatPrefactures, Locataire, ModuleLocataire, ModulePlateforme,
  NouveauLocataire, NouvelleOffre, NouvelleTaxe, Offre, PageLocataires, Prefacture, TarifSaisi, Taxe } from "../../domaine/modele/Locataire";

const LOCATAIRES = "/api/v1/plateforme/locataires";
const OFFRES = "/api/v1/plateforme/offres";
const TAXES = "/api/v1/plateforme/taxes";
const PREFACTURES = "/api/v1/plateforme/prefactures";
const TAILLE = 20;

const chemin = (id: string) => `${LOCATAIRES}/${encodeURIComponent(id)}`;

export class PlateformeGatewayHttp implements PlateformeGateway {
  constructor(private readonly http: ClientHttp) {}

  lister(page: number): Promise<PageLocataires> {
    return this.http.lire<PageLocataires>(`${LOCATAIRES}?page=${String(page)}&taille=${String(TAILLE)}`);
  }

  lire(id: string): Promise<Locataire> {
    return this.http.lire<Locataire>(chemin(id));
  }

  async inscrire(nouveau: NouveauLocataire): Promise<string> {
    return (await this.http.envoyer<{ readonly id: string }>(LOCATAIRES, nouveau)).id;
  }

  async suspendre(id: string, motif: string): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/suspension`, { motif });
  }

  async reactiver(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/reactivation`, {});
  }

  /** L'API répond 404 tant qu'aucune destruction n'est demandée : ce n'est pas une erreur pour la console. */
  async destruction(id: string): Promise<Destruction | null> {
    try {
      return await this.http.lire<Destruction>(`${chemin(id)}/destruction`);
    } catch (erreur) {
      if (erreur instanceof ErreurApi && erreur.statut === 404) return null;
      throw erreur;
    }
  }

  async demanderDestruction(id: string, motif: string, codeConfirmation: string): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/destruction`, { motif, codeConfirmation });
  }

  async approuverDestruction(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/destruction/approbation`, {});
  }

  modules(id: string): Promise<readonly ModuleLocataire[]> {
    return this.http.lire<readonly ModuleLocataire[]>(`${chemin(id)}/modules`);
  }

  async definirModules(id: string, inactifs: readonly string[]): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/modules`, { inactifs });
  }

  async fournisseurIdentite(id: string): Promise<FournisseurIdentiteTenant | null> {
    return (await this.http.lire<{ readonly fournisseur: FournisseurIdentiteTenant | null }>(`${chemin(id)}/fournisseur-identite`)).fournisseur;
  }

  async definirFournisseurIdentite(id: string, fournisseur: FournisseurIdentiteTenant): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/fournisseur-identite`, fournisseur);
  }

  modulesPlateforme(): Promise<readonly ModulePlateforme[]> {
    return this.http.lire<readonly ModulePlateforme[]>("/api/v1/plateforme/modules");
  }

  offres(): Promise<readonly Offre[]> {
    return this.http.lire<readonly Offre[]>(OFFRES);
  }

  async creerOffre(nouvelle: NouvelleOffre): Promise<string> {
    return (await this.http.envoyer<{ readonly id: string }>(OFFRES, nouvelle)).id;
  }

  async modifierOffre(id: string, contenu: ContenuOffre): Promise<void> {
    await this.http.envoyer<unknown>(`${OFFRES}/${encodeURIComponent(id)}`, contenu);
  }

  abonnement(id: string): Promise<Abonnement> {
    return this.http.lire<Abonnement>(`${chemin(id)}/abonnement`);
  }

  async attribuerOffre(id: string, offre: string | null): Promise<void> {
    await this.http.envoyer<unknown>(`${chemin(id)}/abonnement`, { offre });
  }

  async definirTarif(offre: string, tarif: TarifSaisi): Promise<void> {
    await this.http.envoyer<unknown>(`${OFFRES}/${encodeURIComponent(offre)}/tarif`, tarif);
  }

  taxes(): Promise<readonly Taxe[]> {
    return this.http.lire<readonly Taxe[]>(TAXES);
  }

  async creerTaxe(nouvelle: NouvelleTaxe): Promise<string> {
    return (await this.http.envoyer<{ readonly id: string }>(TAXES, nouvelle)).id;
  }

  async modifierTaxe(id: string, contenu: ContenuTaxe): Promise<void> {
    await this.http.envoyer<unknown>(`${TAXES}/${encodeURIComponent(id)}`, contenu);
  }

  prefactures(periode: string): Promise<readonly Prefacture[]> {
    return this.http.lire<readonly Prefacture[]>(`${PREFACTURES}?periode=${encodeURIComponent(periode)}`);
  }

  async calculerPrefactures(periode: string): Promise<number> {
    return (await this.http.envoyer<{ readonly calculees: number }>(`${PREFACTURES}/calcul`, { periode })).calculees;
  }

  async validerPrefacture(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${PREFACTURES}/${encodeURIComponent(id)}/validation`, {});
  }

  exporterPrefactures(periode: string, format: FormatPrefactures): Promise<FichierTelecharge> {
    return this.http.telecharger(`${PREFACTURES}/export?periode=${encodeURIComponent(periode)}&format=${format}`);
  }

  relevesLicences(id: string, criteres: CriteresReleves, page: number): Promise<PageReleves> {
    return this.http.lire<PageReleves>(`${chemin(id)}/licences/releves?${parametresReleves(criteres, page)}`);
  }
}
