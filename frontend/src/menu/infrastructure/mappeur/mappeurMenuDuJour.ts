import type { MenuDuJour, MetsDuJour, PresenceAllergene } from "../../domaine/modele/MenuDuJour";
import type { MenuDuJourDto, MetsDuJourDto } from "../dto/MenuDuJourDto";

function versMets(dto: MetsDuJourDto): MetsDuJour {
  return { recetteId: dto.recetteId, nom: dto.nom, typePlat: dto.typePlat ?? null,
    allergenes: (dto.allergenes ?? []).map((allergene) => ({ id: allergene.id, libelles: allergene.libelles,
      presence: allergene.presence as PresenceAllergene })) };
}

/** Menu du jour lu : listes absentes vides, site, jours et type de plat absents nuls. */
export function versMenuDuJour(dto: MenuDuJourDto): MenuDuJour {
  return { site: dto.site ?? null, sites: dto.sites ?? [], jour: dto.jour ?? null, aujourdhui: dto.aujourdhui ?? null,
    precedent: dto.precedent ?? null, suivant: dto.suivant ?? null, publie: dto.publie,
    repas: (dto.repas ?? []).map((repas) => ({ typeRepasId: repas.typeRepasId, libelles: repas.libelles,
      mets: (repas.mets ?? []).map(versMets) })) };
}
