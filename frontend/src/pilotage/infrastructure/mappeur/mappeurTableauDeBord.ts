import type {
  HorizonIndicateur, IndicateurTableau, ProfilTableau, TableauDeBordPilotage, UniteIndicateur,
} from "../../domaine/modele/TableauDeBord";
import { estProfil } from "../../domaine/regle/tableauDeBord";
import type { IndicateurTableauDto, TableauDeBordPilotageDto } from "../dto/PilotageDto";

const UNITES: readonly UniteIndicateur[] = ["MONTANT", "NOMBRE", "PERSONNES", "POURCENTAGE"];
const HORIZONS: readonly HorizonIndicateur[] = ["PERIODE", "JOUR", "INSTANT"];

function connue<T extends string>(valeurs: readonly T[], recue: string, defaut: T): T {
  return valeurs.find((valeur) => valeur === recue) ?? defaut;
}

function versIndicateur(dto: IndicateurTableauDto): IndicateurTableau {
  return { code: dto.code, unite: connue(UNITES, dto.unite, "NOMBRE"), horizon: connue(HORIZONS, dto.horizon, "INSTANT"),
    disponible: dto.etat === "DISPONIBLE", motif: dto.motif, periode: dto.periode, periodeComparee: dto.periodeComparee,
    nombreSites: dto.nombreSites, valeur: dto.valeur, valeurComparee: dto.valeurComparee, partiel: dto.partiel,
    facteurs: (dto.facteurs ?? []).map((facteur) => ({ code: facteur.code, valeur: facteur.valeur })),
    parSite: (dto.parSite ?? []).map((site) => ({ siteId: site.siteId, nom: site.nom ?? "", valeur: site.valeur })),
    devise: dto.devise ?? null };
}

/** Seuls les profils connus du client sont proposés : un profil ajouté au serveur n'apparaît qu'une fois traduit. */
export function versTableauDeBord(dto: TableauDeBordPilotageDto): TableauDeBordPilotage {
  return { profil: estProfil(dto.profil) ? dto.profil : null,
    profils: (dto.profils ?? []).filter((profil): profil is ProfilTableau => estProfil(profil)),
    periode: dto.periode, periodeComparee: dto.periodeComparee, siteId: dto.siteId,
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "" })),
    indicateurs: (dto.indicateurs ?? []).map(versIndicateur), composition: dto.composition ?? null };
}
