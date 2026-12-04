import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { PartenaireGateway } from "../../application/port/PartenaireGateway";
import type { Affectation, NouveauPartenaire, NouvelleAffectation, Partenaire } from "../../domaine/modele/Partenaire";
import type { AffectationDto } from "../dto/AffectationDto";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { PartenaireDto } from "../dto/PartenaireDto";
import { versAffectation, versDemandeAffectation, versDemandePartenaire, versPartenaire } from "../mappeur/mappeurPartenaire";

const PARTENAIRES = "/api/v1/organisations-partenaires";

function affectations(partenaire: string): string {
  return `${PARTENAIRES}/${encodeURIComponent(partenaire)}/affectations`;
}

export class PartenaireGatewayHttp implements PartenaireGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerPartenaires(): Promise<readonly Partenaire[]> {
    return (await this.http.lire<readonly PartenaireDto[]>(PARTENAIRES)).map(versPartenaire);
  }

  async inscrirePartenaire(nouveau: NouveauPartenaire): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(PARTENAIRES, versDemandePartenaire(nouveau))).id;
  }

  async listerAffectations(partenaire: string): Promise<readonly Affectation[]> {
    return (await this.http.lire<readonly AffectationDto[]>(affectations(partenaire))).map(versAffectation);
  }

  async affecter(partenaire: string, nouvelle: NouvelleAffectation): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(affectations(partenaire), versDemandeAffectation(nouvelle))).id;
  }

  async terminerAffectation(partenaire: string, affectation: string, date: string): Promise<void> {
    await this.http.envoyer<unknown>(`${affectations(partenaire)}/${encodeURIComponent(affectation)}/fin`, { date });
  }
}
