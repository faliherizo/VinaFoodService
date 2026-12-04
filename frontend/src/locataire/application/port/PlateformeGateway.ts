import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";
import type { Abonnement, FournisseurIdentiteTenant, ContenuOffre, ContenuTaxe, Destruction, FormatPrefactures, Locataire, ModuleLocataire, ModulePlateforme,
  NouveauLocataire, NouvelleOffre, NouvelleTaxe, Offre, PageLocataires, Prefacture, TarifSaisi, Taxe } from "../../domaine/modele/Locataire";

/** Console de la plateforme (MT-01, MT-09 b, MT-10 a, MT-10 b) : registre des tenants, statut, destruction attestée, modules, offres. */
export interface PlateformeGateway {
  lister(page: number): Promise<PageLocataires>;
  lire(id: string): Promise<Locataire>;
  inscrire(nouveau: NouveauLocataire): Promise<string>;
  suspendre(id: string, motif: string): Promise<void>;
  reactiver(id: string): Promise<void>;
  /** Aucune demande : `null`. */
  destruction(id: string): Promise<Destruction | null>;
  demanderDestruction(id: string, motif: string, codeConfirmation: string): Promise<void>;
  approuverDestruction(id: string): Promise<void>;
  /** Modules du tenant et leur état (MT-10 a). */
  modules(id: string): Promise<readonly ModuleLocataire[]>;
  /** Désactive ces modules ; tous les autres deviennent actifs. */
  definirModules(id: string, inactifs: readonly string[]): Promise<void>;
  /** Fournisseur d'identité du tenant ; aucun : `null` (MT-12 a). */
  fournisseurIdentite(id: string): Promise<FournisseurIdentiteTenant | null>;
  definirFournisseurIdentite(id: string, fournisseur: FournisseurIdentiteTenant): Promise<void>;
  /** Modules de la plateforme, pour composer une offre (MT-10 b). */
  modulesPlateforme(): Promise<readonly ModulePlateforme[]>;
  /** Catalogue des offres, trié par code. */
  offres(): Promise<readonly Offre[]>;
  creerOffre(nouvelle: NouvelleOffre): Promise<string>;
  modifierOffre(id: string, contenu: ContenuOffre): Promise<void>;
  /** Offre souscrite et licences actives du tenant. */
  abonnement(id: string): Promise<Abonnement>;
  /** Offre `null` : refusée par le serveur sur le champ « offre ». */
  attribuerOffre(id: string, offre: string | null): Promise<void>;
  /** Tarif d'une offre (MT-10 c). */
  definirTarif(offre: string, tarif: TarifSaisi): Promise<void>;
  taxes(): Promise<readonly Taxe[]>;
  creerTaxe(nouvelle: NouvelleTaxe): Promise<string>;
  modifierTaxe(id: string, contenu: ContenuTaxe): Promise<void>;
  prefactures(periode: string): Promise<readonly Prefacture[]>;
  /** Rend le nombre de préfactures calculées. */
  calculerPrefactures(periode: string): Promise<number>;
  validerPrefacture(id: string): Promise<void>;
  exporterPrefactures(periode: string, format: FormatPrefactures): Promise<FichierTelecharge>;
  /** Relevés quotidiens des licences du tenant, lus dans sa portée (VF-32, ENF-16). */
  relevesLicences(id: string, criteres: CriteresReleves, page: number): Promise<PageReleves>;
}
