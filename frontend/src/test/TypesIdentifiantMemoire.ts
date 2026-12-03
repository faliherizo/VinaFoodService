import type { TypesIdentifiantGateway } from "../referentiel/application/port/TypesIdentifiantGateway";
import type { TypeIdentifiant } from "../referentiel/domaine/modele/TypeIdentifiant";

export class TypesIdentifiantMemoire implements TypesIdentifiantGateway {
  constructor(private readonly types: readonly TypeIdentifiant[] | Error) {}

  lister(): Promise<readonly TypeIdentifiant[]> {
    return this.types instanceof Error ? Promise.reject(this.types) : Promise.resolve(this.types);
  }
}
