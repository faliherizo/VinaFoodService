import type { PageListe } from "../../domaine/modele/Annuaire";
import type { EtatJetonScim, GroupeProvisionne, JetonScimEmis, ProtectionAdministration } from "../../domaine/modele/Federation";

/**
 * Fédération du tenant (VF-26, ADR 0111) : jeton SCIM, rôles des groupes provisionnés et second facteur de l'administration. Lectures
 * sous `identite.lire`, écritures sous `identite.administrer`.
 */
export interface FederationGateway {
  lireJetonScim(): Promise<EtatJetonScim>;
  /** Émet un nouveau jeton, qui remplace l'ancien ; le jeton n'est rendu que cette fois. */
  emettreJetonScim(): Promise<JetonScimEmis>;
  revoquerJetonScim(): Promise<void>;
  listerGroupes(page: number): Promise<PageListe<GroupeProvisionne>>;
  /** Remplace les rôles liés au groupe ; les membres les reçoivent dès leur requête suivante. */
  lierRoles(groupe: string, roleIds: readonly string[]): Promise<void>;
  lireProtection(): Promise<ProtectionAdministration>;
  /** Refusé (422) si l'on exige le second facteur depuis une session qui n'en porte pas la preuve. */
  definirProtection(protection: ProtectionAdministration): Promise<void>;
}
