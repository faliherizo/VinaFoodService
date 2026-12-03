export type StatutLocataire = "ACTIF" | "SUSPENDU";

/** Tenant du registre de la plateforme (MT-01). */
export interface Locataire {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly languesActives: readonly string[];
  readonly fuseauHoraire: string;
  readonly administrateurInitial: string;
  readonly statut: StatutLocataire;
  readonly motifSuspension: string | null;
}

export interface PageLocataires {
  readonly elements: readonly Locataire[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface NouveauLocataire {
  readonly code: string;
  readonly nom: string;
  readonly languesActives: readonly string[];
  readonly fuseauHoraire: string;
  readonly administrateurInitial: string;
}

/** Attestation de destruction (MT-09 b) : décompte par table, total, empreinte SHA-256, expiration des sauvegardes. */
export interface AttestationDestruction {
  readonly approbateur: string;
  readonly executeeLe: string;
  readonly decompte: Readonly<Record<string, number>>;
  readonly total: number;
  readonly sauvegardesExpirentLe: string;
  readonly empreinte: string;
}

/** Demande de destruction et, une fois exécutée, son attestation. */
export interface Destruction {
  readonly demandeur: string;
  readonly motif: string;
  readonly demandeeLe: string;
  readonly attestation: AttestationDestruction | null;
}

/** Module fonctionnel d'un tenant (MT-10 a) : code, appartenance au socle (jamais désactivable), état, modules requis. */
export interface ModuleLocataire {
  readonly code: string;
  readonly estSocle: boolean;
  readonly estActif: boolean;
  readonly dependances: readonly string[];
}

/** Module de la plateforme (MT-10 b) : socle toujours compris, modules requis ; sert à composer une offre. */
export interface ModulePlateforme {
  readonly code: string;
  readonly estSocle: boolean;
  readonly dependances: readonly string[];
}

/** Contenu modifiable d'une offre (MT-10 b) ; plafond `null` : aucune limite ; licences `null` : non saisies. */
export interface ContenuOffre {
  readonly nom: string;
  readonly modulesInclus: readonly string[];
  readonly modulesOptionnels: readonly string[];
  readonly licencesIncluses: number | null;
  readonly plafondLicences: number | null;
}

export interface NouvelleOffre extends ContenuOffre {
  readonly code: string;
}

/** Tarif d'une offre (MT-10 c) : abonnement par période, licence en sus du quota, prix par module optionnel. */
export interface Tarif {
  readonly abonnement: number;
  readonly licenceEnSus: number;
  readonly modules: Readonly<Record<string, number>>;
}

/** Tarif tel que saisi : `null` pour un montant non saisi, refusé par le serveur sur son champ. */
export interface TarifSaisi {
  readonly abonnement: number | null;
  readonly licenceEnSus: number | null;
  readonly modules: Readonly<Record<string, number | null>>;
}

/** Offre du catalogue de la plateforme (MT-10 b) et son tarif (MT-10 c). */
export interface Offre extends NouvelleOffre {
  readonly id: string;
  readonly licencesIncluses: number;
  readonly tarif: Tarif;
}

/** Abonnement d'un tenant (MT-10 b) : offre souscrite (`null` s'il n'en a pas) et licences nommées utilisées. */
export interface Abonnement {
  readonly offre: Offre | null;
  readonly licencesActives: number;
}

/** Place d'un module dans une offre. */
export type PlaceModule = "aucune" | "inclus" | "optionnel";

/** Taxe de la plateforme (MT-10 c), saisie par l'opératrice : aucun taux dans le code. */
export interface ContenuTaxe {
  readonly libelle: string;
  readonly taux: number | null;
  readonly ordre: number | null;
  readonly estActive: boolean;
}

export interface NouvelleTaxe extends ContenuTaxe {
  readonly code: string;
}

export interface Taxe extends NouvelleTaxe {
  readonly id: string;
  readonly taux: number;
  readonly ordre: number;
}

/** Nature d'une ligne de préfacture. */
export type TypeLigne = "ABONNEMENT" | "LICENCES_EN_SUS" | "MODULE_OPTIONNEL";

export interface LignePrefacture {
  readonly type: TypeLigne;
  readonly reference: string;
  readonly quantite: number;
  readonly prixUnitaire: number;
  readonly montant: number;
}

export interface TaxePrefacture {
  readonly code: string;
  readonly libelle: string;
  readonly taux: number;
  readonly montant: number;
}

/** Préfacture d'un tenant pour une période (MT-10 c) ; `valideePar` nul tant qu'elle est un brouillon. */
export interface Prefacture {
  readonly id: string;
  readonly periode: string;
  readonly locataire: string;
  readonly codeLocataire: string;
  readonly nomLocataire: string;
  readonly lignes: readonly LignePrefacture[];
  readonly taxes: readonly TaxePrefacture[];
  readonly sousTotal: number;
  readonly total: number;
  readonly valideePar: string | null;
  readonly valideeLe: string | null;
}

/** Format d'export vers le logiciel comptable. */
export type FormatPrefactures = "csv" | "xlsx";

/** Fournisseur d'identité OIDC d'un tenant (MT-12 a, ADR 0036) : client public, aucun secret. */
export interface FournisseurIdentiteTenant {
  readonly emetteur: string;
  readonly adresseCles: string;
  readonly clientId: string;
  readonly audience: string;
  readonly etendue: string;
  readonly revendicationSujet: string;
  readonly estActif: boolean;
  /** Proposée dans la liste de la page Connexion (MT-12 b) ; masquée par défaut. */
  readonly estVisibleAuChoix: boolean;
}
