import type {
  CoutEstime, DecisionDemande, DemandeAExaminer, DemandeEstimation, Denree, DetailDemande, EtatDemande, ImputationTraiteur, MaDemande,
  Mets, NouvelleDemande, PageListe, ParametresTraiteur, ReferencesTraiteur, SaisieDemande, SaisieImputationTraiteur,
  SaisieParametresTraiteur,
} from "../../domaine/modele/Traiteur";

/** Référentiels du tenant pour le traiteur : types, unités, sites de la portée, délai minimal (EF-57). */
export interface ReferencesTraiteurGateway {
  references(): Promise<ReferencesTraiteur>;
}

/** Espace résident : ses demandes seulement (portée d'organisation, ADR 0101). */
export interface DemandesResidentGateway {
  mesDemandes(page: number): Promise<PageListe<MaDemande>>;
  deposer(nouvelle: NouvelleDemande): Promise<string>;
  modifier(demandeId: string, saisie: SaisieDemande): Promise<void>;
  annuler(demandeId: string): Promise<void>;
  /** Retire l'adresse où le résident est avisé, tant que la demande n'est pas finale (ADR 0171). */
  retirerAvis(demandeId: string): Promise<void>;
}

/** Examen par le chef : demandes des sites de sa portée, décisions, service, estimation du coût. */
export interface ExamenTraiteurGateway {
  demandes(siteId: string, etats: readonly EtatDemande[], page: number): Promise<PageListe<DemandeAExaminer>>;
  demande(demandeId: string): Promise<DetailDemande>;
  decider(decision: DecisionDemande): Promise<void>;
  servir(demandeId: string): Promise<void>;
  estimer(demande: DemandeEstimation): Promise<CoutEstime>;
  mets(page: number): Promise<PageListe<Mets>>;
  denrees(texte: string): Promise<readonly Denree[]>;
}

/** Paramètres du service de traiteur du tenant, versionnés (ADR 0040). */
export interface ParametresTraiteurGateway {
  lireParametres(): Promise<ParametresTraiteur>;
  remplacerParametres(saisie: SaisieParametresTraiteur, version: number): Promise<void>;
  /** Catégorie d'imputation et forfaits par type des services servis (ADR 0176). */
  lireImputation(): Promise<ImputationTraiteur>;
  remplacerImputation(saisie: SaisieImputationTraiteur, version: number): Promise<void>;
}

export type TraiteurGateway = ReferencesTraiteurGateway & DemandesResidentGateway & ExamenTraiteurGateway & ParametresTraiteurGateway;
