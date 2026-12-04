import { decouper } from "../commun/domaine/regle/pagination";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FederationGateway } from "../identite/application/port/FederationGateway";
import type { PageListe } from "../identite/domaine/modele/Annuaire";
import type { EtatJetonScim, GroupeProvisionne, JetonScimEmis, ProtectionAdministration } from "../identite/domaine/modele/Federation";

/** Jeton fictif rendu à chaque émission (tenant de démonstration, secret de 43 caractères). */
export const JETON_EMIS = `0f3c2b1a-0000-4000-8000-00000000d3a0.${"k".repeat(43)}`;
const EMIS_LE = "2026-12-04T12:00:00Z";

/**
 * Doublure de la fédération du tenant : un jeton à la fois, groupes paginés par dix, au plus 50 rôles liés, preuve refusée sur son champ
 * (400) et second facteur exigé refusé (422) quand la session n'en porte pas la preuve, comme le fait l'API.
 */
export class FederationMemoire implements FederationGateway {
  jeton: EtatJetonScim = { actif: false, emisLe: null };
  groupes: GroupeProvisionne[] = [];
  protection: ProtectionAdministration = { secondFacteurExige: false, preuve: "mfa" };
  /** Preuves de la session courante (`amr`, `acrs`). */
  preuvesSession: readonly string[] = ["pwd"];

  lireJetonScim(): Promise<EtatJetonScim> {
    return Promise.resolve(this.jeton);
  }

  emettreJetonScim(): Promise<JetonScimEmis> {
    this.jeton = { actif: true, emisLe: EMIS_LE };
    return Promise.resolve({ jeton: JETON_EMIS, emisLe: EMIS_LE });
  }

  revoquerJetonScim(): Promise<void> {
    this.jeton = { actif: false, emisLe: null };
    return Promise.resolve();
  }

  listerGroupes(page: number): Promise<PageListe<GroupeProvisionne>> {
    const decoupe = decouper(this.groupes, page);
    return Promise.resolve({ elements: decoupe.visibles, page: decoupe.page, totalPages: decoupe.totalPages });
  }

  lierRoles(groupe: string, roleIds: readonly string[]): Promise<void> {
    if (roleIds.length > 50) return Promise.reject(new ErreurApi(422, "identite.scim.trop-de-roles"));
    const index = this.groupes.findIndex((candidat) => candidat.id === groupe);
    if (index < 0) return Promise.reject(new ErreurApi(404, "identite.scim.groupe-introuvable"));
    this.groupes = this.groupes.with(index, { ...this.groupes[index], roleIds: [...roleIds] } as GroupeProvisionne);
    return Promise.resolve();
  }

  lireProtection(): Promise<ProtectionAdministration> {
    return Promise.resolve(this.protection);
  }

  definirProtection(protection: ProtectionAdministration): Promise<void> {
    if (!/^[A-Za-z0-9._:-]{1,64}$/u.test(protection.preuve)) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "preuve", code: "identite.protection.preuve-invalide" }]));
    }
    const prouvee = this.preuvesSession.some((preuve) => ["otp", "mfa", protection.preuve].includes(preuve));
    if (protection.secondFacteurExige && !prouvee) {
      return Promise.reject(new ErreurApi(422, "identite.protection.second-facteur-requis"));
    }
    this.protection = protection;
    return Promise.resolve();
  }
}
