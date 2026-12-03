import type { Attribution, NouvelleAttribution } from "../../domaine/modele/Acces";
import type { AttributionDto } from "../dto/AccesDto";

/** Une portée absente du JSON devient `null` (tout le tenant). */
export function versAttribution(dto: AttributionDto): Attribution {
  return { id: dto.id, roleId: dto.roleId, codeRole: dto.codeRole, installationId: dto.installationId ?? null };
}

/** Rôle non choisi : absent (le serveur répond « rôle requis ») ; installation vide : tout le tenant. */
export function versDemandeAttribution(nouvelle: NouvelleAttribution): Record<string, string> {
  return {
    ...(nouvelle.roleId === "" ? {} : { roleId: nouvelle.roleId }),
    ...(nouvelle.installationId === "" ? {} : { installationId: nouvelle.installationId }),
  };
}
