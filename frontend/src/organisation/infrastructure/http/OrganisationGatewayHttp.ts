import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { OrganisationGateway } from "../../application/port/OrganisationGateway";
import type {
  Installation, NouvelleInstallation, NouvelleStructure, ParametresOrganisation, TypeInstallation, Unite,
} from "../../domaine/modele/Installation";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { InstallationDto } from "../dto/InstallationDto";
import type { ParametresOrganisationDto } from "../dto/ParametresOrganisationDto";
import type { TypeInstallationDto } from "../dto/TypeInstallationDto";
import type { UniteDto } from "../dto/UniteDto";
import { versDemandeInstallation, versInstallation, versParametres, versTypeInstallation } from "../mappeur/mappeurOrganisation";

const INSTALLATIONS = "/api/v1/installations";

export class OrganisationGatewayHttp implements OrganisationGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerInstallations(): Promise<readonly Installation[]> {
    const dtos = await this.http.lire<readonly InstallationDto[]>(INSTALLATIONS);
    return dtos.map(versInstallation);
  }

  async listerTypes(): Promise<readonly TypeInstallation[]> {
    const dtos = await this.http.lire<readonly TypeInstallationDto[]>(`${INSTALLATIONS}/types`);
    return dtos.map(versTypeInstallation);
  }

  async lireParametres(): Promise<ParametresOrganisation> {
    return versParametres(await this.http.lire<ParametresOrganisationDto>(`${INSTALLATIONS}/parametres`));
  }

  async designerCatalogueTypes(catalogue: string): Promise<void> {
    await this.http.envoyer<unknown>(`${INSTALLATIONS}/parametres`,
      { catalogueTypesInstallationId: catalogue === "" ? null : catalogue });
  }

  async creerInstallation(nouvelle: NouvelleInstallation): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(INSTALLATIONS, versDemandeInstallation(nouvelle))).id;
  }

  async fermerInstallation(installation: string, date: string): Promise<void> {
    await this.http.envoyer<unknown>(`${INSTALLATIONS}/${encodeURIComponent(installation)}/fermeture`, { date });
  }

  listerUnites(installation: string): Promise<readonly Unite[]> {
    return this.http.lire<readonly UniteDto[]>(`${INSTALLATIONS}/${encodeURIComponent(installation)}/unites`);
  }

  async creerUnite(installation: string, nouvelle: NouvelleStructure): Promise<string> {
    const chemin = `${INSTALLATIONS}/${encodeURIComponent(installation)}/unites`;
    return (await this.http.envoyer<IdentifiantCreeDto>(chemin, nouvelle)).id;
  }
}
