import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { AccesGateway } from "../../application/port/AccesGateway";
import type {
  Attribution, CibleRattachement, IdentiteExterne, InstallationPortee, Invitation, NouveauRole, NouvelleAttribution, NouvelUtilisateur, OrganisationRattachable, PageUtilisateurs,
  ParametresSession, RattachementUtilisateur, Role,
  SaisieParametresSession,
} from "../../domaine/modele/Acces";
import type {
  AttributionDto, IdentifiantCreeDto, OrganisationRattachableDto, OrganisationUtilisateurDto, PageUtilisateursDto, ParametresSessionDto,
} from "../dto/AccesDto";
import { versAttribution, versDemandeAttribution, versDemandeRattachement, versRattachement } from "../mappeur/mappeurAcces";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";

const ACCES = "/api/v1/acces";

function utilisateur(id: string): string {
  return `${ACCES}/utilisateurs/${encodeURIComponent(id)}`;
}

export class AccesGatewayHttp implements AccesGateway {
  constructor(private readonly http: ClientHttp) {}

  listerPermissions(): Promise<readonly string[]> {
    return this.http.lire<readonly string[]>(`${ACCES}/permissions`);
  }

  listerRoles(): Promise<readonly Role[]> {
    return this.http.lire<readonly Role[]>(`${ACCES}/roles`);
  }

  async creerRole(nouveau: NouveauRole): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${ACCES}/roles`, nouveau)).id;
  }

  async listerUtilisateurs(page: number): Promise<PageUtilisateurs> {
    const dto = await this.http.lire<PageUtilisateursDto>(`${ACCES}/utilisateurs?page=${String(page)}&taille=${String(TAILLE_PAGE)}`);
    return { elements: dto.elements, page: dto.page, totalPages: dto.totalPages };
  }

  async inscrireUtilisateur(nouvel: NouvelUtilisateur): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${ACCES}/utilisateurs`, nouvel)).id;
  }

  async changerEtat(id: string, actif: boolean): Promise<void> {
    await this.http.envoyer<unknown>(`${utilisateur(id)}/${actif ? "reactivation" : "desactivation"}`, {});
  }

  async listerAttributions(id: string): Promise<readonly Attribution[]> {
    return (await this.http.lire<readonly AttributionDto[]>(`${utilisateur(id)}/attributions`)).map(versAttribution);
  }

  async attribuer(id: string, nouvelle: NouvelleAttribution): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${utilisateur(id)}/attributions`, versDemandeAttribution(nouvelle))).id;
  }

  listerIdentites(id: string): Promise<readonly IdentiteExterne[]> {
    return this.http.lire<readonly IdentiteExterne[]>(`${utilisateur(id)}/identites`);
  }

  async rattacherIdentite(id: string, sujetExterne: string): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${utilisateur(id)}/identites`, { sujetExterne })).id;
  }

  async detacherIdentite(id: string, identite: string): Promise<void> {
    await this.http.envoyer<unknown>(`${utilisateur(id)}/identites/${encodeURIComponent(identite)}/retrait`, {});
  }

  inviter(id: string): Promise<Invitation> {
    return this.http.envoyer<Invitation>(`${utilisateur(id)}/invitation`, {});
  }

  async lireParametresSession(): Promise<ParametresSession> {
    const lus = await this.http.lire<ParametresSessionDto>(`${ACCES}/session`);
    return { inactiviteMinutes: lus.inactiviteMinutes, dureeAbsolueMinutes: lus.dureeAbsolueMinutes ?? null };
  }

  async definirParametresSession(saisie: SaisieParametresSession): Promise<void> {
    await this.http.envoyer<unknown>(`${ACCES}/session`,
      { inactiviteMinutes: saisie.inactiviteMinutes, dureeAbsolueMinutes: saisie.dureeAbsolueMinutes });
  }

  async retirerAttribution(id: string, attribution: string): Promise<void> {
    await this.http.envoyer<unknown>(`${utilisateur(id)}/attributions/${encodeURIComponent(attribution)}/retrait`, {});
  }

  listerInstallations(): Promise<readonly InstallationPortee[]> {
    return this.http.lire<readonly InstallationPortee[]>("/api/v1/installations");
  }

  async listerOrganisations(): Promise<readonly OrganisationRattachable[]> {
    return (await this.http.lire<readonly OrganisationRattachableDto[]>("/api/v1/organisations-partenaires"))
      .map(({ id, code, nom, nature }) => ({ id, code, nom, nature }));
  }

  async lireOrganisation(id: string): Promise<RattachementUtilisateur> {
    return versRattachement(await this.http.lire<OrganisationUtilisateurDto>(`${utilisateur(id)}/organisation`));
  }

  async definirOrganisation(id: string, cible: CibleRattachement): Promise<void> {
    await this.http.remplacer<unknown>(`${utilisateur(id)}/organisation`, versDemandeRattachement(cible));
  }

  retirerOrganisation(id: string): Promise<void> {
    return this.http.supprimer(`${utilisateur(id)}/organisation`);
  }
}
