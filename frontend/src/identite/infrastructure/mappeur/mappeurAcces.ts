import type { Attribution, CibleRattachement, NouvelleAttribution, PeriodeRattachement, RattachementUtilisateur } from "../../domaine/modele/Acces";
import type { AttributionDto, OrganisationUtilisateurDto, PeriodeAppartenanceDto } from "../dto/AccesDto";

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

/** Seul DONNEUR_ORDRE désigne le donneur d'ordre ; un partenaire sans identifiant reste un partenaire, inconnu (ADR 0201). */
function versCible(rattachement: PeriodeAppartenanceDto["rattachement"], partenaireId: string | null | undefined): CibleRattachement {
  return rattachement === "DONNEUR_ORDRE" ? { nature: "DONNEUR_ORDRE" }
    : { nature: "ORGANISATION_PARTENAIRE", partenaireId: partenaireId ?? "" };
}

function versPeriode(dto: PeriodeAppartenanceDto): PeriodeRattachement {
  return { cible: versCible(dto.rattachement, dto.partenaireId), debut: dto.debut, fin: dto.fin ?? null };
}

/** AUCUN, ou un rattachement sans début : aucun rattachement en vigueur, donc aucun accès (ADR 0201). */
export function versRattachement(dto: OrganisationUtilisateurDto): RattachementUtilisateur {
  const enVigueur = dto.rattachement === "AUCUN" || dto.depuis === null || dto.depuis === undefined ? null
    : { cible: versCible(dto.rattachement, dto.partenaireId), debut: dto.depuis, fin: null };
  return { enVigueur, periodes: dto.periodes.map(versPeriode) };
}

/** Le donneur d'ordre est désigné explicitement, jamais par l'absence de partenaire. */
export function versDemandeRattachement(cible: CibleRattachement): Record<string, string | boolean> {
  return cible.nature === "DONNEUR_ORDRE" ? { donneurOrdre: true } : { partenaireId: cible.partenaireId };
}
