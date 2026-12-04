import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { OrganisationGateway } from "../../application/port/OrganisationGateway";
import type {
  DesignationCatalogues, Installation, LieuStockage, ModificationInstallation, NouveauLieuStockage, NouvelleInstallation, NouvelleStructure,
  ParametresOrganisation, Region, TypeStructure,
} from "../../domaine/modele/Installation";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { InstallationDto } from "../dto/InstallationDto";
import type { LieuStockageDto } from "../dto/LieuStockageDto";
import type { ParametresOrganisationDto } from "../dto/ParametresOrganisationDto";
import type { RegionDto } from "../dto/RegionDto";
import type { TypeStructureDto } from "../dto/TypeStructureDto";
import {
  versDemandeInstallation, versDemandeLieuStockage, versDemandeModificationInstallation, versInstallation, versLieuStockage, versParametres, versTypeStructure,
} from "../mappeur/mappeurOrganisation";

const INSTALLATIONS = "/api/v1/installations";
const REGIONS = "/api/v1/regions";

export class OrganisationGatewayHttp implements OrganisationGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerInstallations(): Promise<readonly Installation[]> {
    const dtos = await this.http.lire<readonly InstallationDto[]>(INSTALLATIONS);
    return dtos.map(versInstallation);
  }

  async listerTypes(): Promise<readonly TypeStructure[]> {
    const dtos = await this.http.lire<readonly TypeStructureDto[]>(`${INSTALLATIONS}/types`);
    return dtos.map(versTypeStructure);
  }

  async listerTypesLieux(): Promise<readonly TypeStructure[]> {
    const dtos = await this.http.lire<readonly TypeStructureDto[]>(`${INSTALLATIONS}/types-lieux`);
    return dtos.map(versTypeStructure);
  }

  async lireParametres(): Promise<ParametresOrganisation> {
    return versParametres(await this.http.lire<ParametresOrganisationDto>(`${INSTALLATIONS}/parametres`));
  }

  async designerCatalogues(designation: DesignationCatalogues): Promise<void> {
    await this.http.envoyer<unknown>(`${INSTALLATIONS}/parametres`, {
      catalogueTypesInstallationId: designation.typesSite === "" ? null : designation.typesSite,
      catalogueTypesLieuxId: designation.typesLieux === "" ? null : designation.typesLieux,
    });
  }

  async creerInstallation(nouvelle: NouvelleInstallation): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(INSTALLATIONS, versDemandeInstallation(nouvelle))).id;
  }

  async lireInstallation(installation: string): Promise<Installation> {
    return versInstallation(await this.http.lire<InstallationDto>(`${INSTALLATIONS}/${encodeURIComponent(installation)}`));
  }

  async modifierInstallation(installation: string, modification: ModificationInstallation, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${INSTALLATIONS}/${encodeURIComponent(installation)}`,
      versDemandeModificationInstallation(modification), version);
  }

  async fermerInstallation(installation: string, date: string): Promise<void> {
    await this.http.envoyer<unknown>(`${INSTALLATIONS}/${encodeURIComponent(installation)}/fermeture`, { date });
  }

  async listerLieuxStockage(installation: string): Promise<readonly LieuStockage[]> {
    const dtos = await this.http.lire<readonly LieuStockageDto[]>(`${INSTALLATIONS}/${encodeURIComponent(installation)}/lieux-stockage`);
    return dtos.map(versLieuStockage);
  }

  async ouvrirLieuStockage(installation: string, nouveau: NouveauLieuStockage): Promise<string> {
    const chemin = `${INSTALLATIONS}/${encodeURIComponent(installation)}/lieux-stockage`;
    return (await this.http.envoyer<IdentifiantCreeDto>(chemin, versDemandeLieuStockage(nouveau))).id;
  }

  listerRegions(): Promise<readonly Region[]> {
    return this.http.lire<readonly RegionDto[]>(REGIONS);
  }

  async creerRegion(nouvelle: NouvelleStructure): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(REGIONS, nouvelle)).id;
  }
}
