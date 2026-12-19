import type { Axe, EvolutionCouts, LigneRapport, Periodicite, RapportCouts, ReferencesPilotage, TypeRapport } from "../../domaine/modele/Rapport";
import { AXES, PERIODICITES, RAPPORTS } from "../../domaine/regle/rapports";
import type { EvolutionCoutsDto, LigneRapportDto, RapportCoutsDto, ReferencesPilotageDto } from "../dto/PilotageDto";

/** Seules les valeurs connues du client sont retenues : une valeur ajoutée au serveur n'est pas proposée avant d'être traduite. */
function connues<T extends string>(valeurs: readonly T[], recues: readonly string[] | undefined): readonly T[] {
  return valeurs.filter((valeur) => (recues ?? []).includes(valeur));
}

function connue<T extends string>(valeurs: readonly T[], recue: string, defaut: T): T {
  return valeurs.find((valeur) => valeur === recue) ?? defaut;
}

export function versReferences(dto: ReferencesPilotageDto): ReferencesPilotage {
  const axes = connues<Axe>(AXES, dto.axes);
  return {
    sites: (dto.sites ?? []).map((site) => ({ id: site.id, nom: site.nom ?? "" })),
    organisationEntiere: dto.organisationEntiere,
    rapports: connues<TypeRapport>(RAPPORTS, dto.rapports),
    periodicites: connues<Periodicite>(PERIODICITES, dto.periodicites),
    axes: dto.organisationEntiere ? axes : axes.filter((axe) => axe !== "ORGANISATION"),
  };
}

export function versLigne(dto: LigneRapportDto): LigneRapport {
  return { cle: dto.cle, libelle: dto.libelle, montantA: dto.montantA, montantB: dto.montantB, ecart: dto.ecart,
    ecartPourcentage: dto.ecartPourcentage, quantiteA: dto.quantiteA, quantiteB: dto.quantiteB, coutUnitaireA: dto.coutUnitaireA,
    coutUnitaireB: dto.coutUnitaireB, ecartMoyenne: dto.ecartMoyenne, partielA: dto.partielA, partielB: dto.partielB,
    attribution: dto.attribution === null ? null : { prix: dto.attribution.prix, ingredients: dto.attribution.ingredients,
      recettes: dto.attribution.recettes } };
}

export function versRapport(dto: RapportCoutsDto): RapportCouts {
  const { lignes } = dto;
  return {
    rapport: connue(RAPPORTS, dto.rapport, "SERVI"),
    periodicite: connue(PERIODICITES, dto.periodicite, "MENSUELLE"),
    axe: connue(AXES, dto.axe, "SITE"),
    periodeA: { debut: dto.periodeA.debut, fin: dto.periodeA.fin },
    periodeB: dto.periodeB === null ? null : { debut: dto.periodeB.debut, fin: dto.periodeB.fin },
    total: versLigne(dto.total),
    lignes: { elements: (lignes.elements ?? []).map(versLigne), page: lignes.page,
      totalPages: lignes.totalPages ?? Math.max(1, Math.ceil(lignes.total / Math.max(lignes.taille, 1))) },
    explication: { ...dto.explication, repasExclus: dto.explication.repasExclus ?? 0 },
  };
}

export function versEvolution(dto: EvolutionCoutsDto): EvolutionCouts {
  return {
    rapport: connue(RAPPORTS, dto.rapport, "SERVI"),
    periodicite: connue(PERIODICITES, dto.periodicite, "MENSUELLE"),
    points: (dto.points ?? []).map((point) => ({ ...point })),
  };
}
