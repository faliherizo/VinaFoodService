import type {
  Attribution, IdentiteExterne, InstallationPortee, Invitation, NouveauRole, NouvelleAttribution, NouvelUtilisateur, OrganisationRattachable, PageUtilisateurs,
  ParametresSession, Role,
  SaisieParametresSession,
} from "../../domaine/modele/Acces";

/** Administration des accès du tenant (MT-07) : rôles, utilisateurs, attributions. */
export interface AccesGateway {
  listerPermissions(): Promise<readonly string[]>;
  listerRoles(): Promise<readonly Role[]>;
  creerRole(nouveau: NouveauRole): Promise<string>;
  listerUtilisateurs(page: number): Promise<PageUtilisateurs>;
  inscrireUtilisateur(nouvel: NouvelUtilisateur): Promise<string>;
  changerEtat(utilisateur: string, actif: boolean): Promise<void>;
  listerAttributions(utilisateur: string): Promise<readonly Attribution[]>;
  attribuer(utilisateur: string, nouvelle: NouvelleAttribution): Promise<string>;
  retirerAttribution(utilisateur: string, attribution: string): Promise<void>;
  /** Identités du fournisseur de l'organisation rattachées à ce compte (MT-12 a). */
  listerIdentites(utilisateur: string): Promise<readonly IdentiteExterne[]>;
  rattacherIdentite(utilisateur: string, sujetExterne: string): Promise<string>;
  detacherIdentite(utilisateur: string, identite: string): Promise<void>;
  /** Code d'invitation à usage unique, valable 72 heures ; il remplace l'invitation précédente du compte. */
  inviter(utilisateur: string): Promise<Invitation>;
  /** Délai d'inactivité (ST-25) et durée absolue de session (VM-02b) du tenant, en minutes. */
  lireParametresSession(): Promise<ParametresSession>;
  /** Remplace les deux paramètres : la durée absolue est toujours envoyée, null pour celle de la plateforme. */
  definirParametresSession(saisie: SaisieParametresSession): Promise<void>;
  /** Installations du tenant proposées comme portée. */
  listerInstallations(): Promise<readonly InstallationPortee[]>;
  /** Organisations partenaires du tenant, proposées au rattachement (VF-01c). */
  listerOrganisations(): Promise<readonly OrganisationRattachable[]>;
  /** Organisation partenaire de l'utilisateur ; null : il relève du donneur d'ordre. */
  lireOrganisation(utilisateur: string): Promise<string | null>;
  definirOrganisation(utilisateur: string, organisation: string): Promise<void>;
  /** Sans effet s'il n'était rattaché à aucune organisation. */
  retirerOrganisation(utilisateur: string): Promise<void>;
}
