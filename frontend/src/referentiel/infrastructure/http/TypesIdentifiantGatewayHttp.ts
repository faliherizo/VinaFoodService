import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { TypesIdentifiantGateway } from "../../application/port/TypesIdentifiantGateway";
import type { TypeIdentifiant } from "../../domaine/modele/TypeIdentifiant";
import type { TypeIdentifiantDto } from "../dto/TypeIdentifiantDto";
import { versTypeIdentifiant } from "../mappeur/mappeurTypeIdentifiant";

export class TypesIdentifiantGatewayHttp implements TypesIdentifiantGateway {
  constructor(private readonly http: ClientHttp) {}

  async lister(): Promise<readonly TypeIdentifiant[]> {
    const dtos = await this.http.lire<readonly TypeIdentifiantDto[]>("/api/v1/referentiels/types-identifiant");
    return dtos.map(versTypeIdentifiant);
  }
}
