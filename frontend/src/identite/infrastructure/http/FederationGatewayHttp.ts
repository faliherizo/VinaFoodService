import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { FederationGateway } from "../../application/port/FederationGateway";
import type { PageListe } from "../../domaine/modele/Annuaire";
import type { EtatJetonScim, GroupeProvisionne, JetonScimEmis, ProtectionAdministration } from "../../domaine/modele/Federation";
import type { PageDto } from "../dto/AnnuaireDto";
import type { EtatJetonScimDto, GroupeProvisionneDto, JetonScimEmisDto, ProtectionAdministrationDto } from "../dto/FederationDto";
import { versPageListe } from "../mappeur/mappeurAnnuaire";

const SCIM = "/api/v1/acces/scim";
const GROUPES = "/api/v1/acces/groupes-provisionnes";
const PROTECTION = "/api/v1/acces/protection-administration";

/** Fédération du tenant (VF-26, ADR 0111) : jeton SCIM, rôles des groupes provisionnés, second facteur de l'administration. */
export class FederationGatewayHttp implements FederationGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireJetonScim(): Promise<EtatJetonScim> {
    const dto = await this.http.lire<EtatJetonScimDto>(SCIM);
    return { actif: dto.actif, emisLe: dto.emisLe ?? null };
  }

  async emettreJetonScim(): Promise<JetonScimEmis> {
    const dto = await this.http.envoyer<JetonScimEmisDto>(`${SCIM}/jeton`);
    return { jeton: dto.jeton, emisLe: dto.emisLe };
  }

  revoquerJetonScim(): Promise<void> {
    return this.http.supprimer(`${SCIM}/jeton`);
  }

  async listerGroupes(page: number): Promise<PageListe<GroupeProvisionne>> {
    return versPageListe(await this.http.lire<PageDto<GroupeProvisionneDto>>(
      `${GROUPES}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }

  async lierRoles(groupe: string, roleIds: readonly string[]): Promise<void> {
    await this.http.remplacer<unknown>(`${GROUPES}/${encodeURIComponent(groupe)}/roles`, { roleIds });
  }

  async lireProtection(): Promise<ProtectionAdministration> {
    const dto = await this.http.lire<ProtectionAdministrationDto>(PROTECTION);
    return { secondFacteurExige: dto.secondFacteurExige, preuve: dto.preuve };
  }

  async definirProtection(protection: ProtectionAdministration): Promise<void> {
    const corps: ProtectionAdministrationDto = { secondFacteurExige: protection.secondFacteurExige, preuve: protection.preuve };
    await this.http.remplacer<unknown>(PROTECTION, corps);
  }
}
