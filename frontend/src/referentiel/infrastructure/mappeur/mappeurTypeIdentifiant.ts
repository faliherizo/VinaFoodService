import type { Sensibilite, TypeIdentifiant } from "../../domaine/modele/TypeIdentifiant";
import type { TypeIdentifiantDto } from "../dto/TypeIdentifiantDto";

const SENSIBILITES: readonly Sensibilite[] = ["FAIBLE", "MODEREE", "ELEVEE"];

/** Une sensibilité inconnue est traitée comme élevée : en cas de doute, on protège davantage. */
export function versTypeIdentifiant(dto: TypeIdentifiantDto): TypeIdentifiant {
  const sensibilite = SENSIBILITES.find((valeur) => valeur === dto.sensibilite) ?? "ELEVEE";
  return { id: dto.id, code: dto.code, libelles: dto.libelles, sensibilite, estActif: dto.estActif };
}
