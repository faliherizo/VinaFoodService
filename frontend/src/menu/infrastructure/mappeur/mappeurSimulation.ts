import type { EtatCycle } from "../../domaine/modele/Cycle";
import type {
  ComparaisonScenarios, DemandeSimulation, NouveauScenario, SaisieVariation, ScenarioResume, Simulation, VariationSimulee,
} from "../../domaine/modele/Simulation";
import type {
  ComparaisonScenariosDto, DemandeScenarioDto, DemandeSimulationDto, ScenarioResumeDto, SimulationDto, VariationSimulationDto,
  VariationSimuleeDto,
} from "../dto/SimulationDto";

function texte(valeur: string): string | null {
  const nettoyee = valeur.trim();
  return nettoyee === "" ? null : nettoyee;
}

function nombre(valeur: string): number | null {
  const nettoyee = valeur.trim().replace(",", ".");
  return nettoyee === "" ? null : Number(nettoyee);
}

/** Variation envoyée : seuls les champs de sa nature, les autres nuls ; le serveur nomme ce qui manque. */
export function versVariationDto(saisie: SaisieVariation): VariationSimulationDto {
  const vide: VariationSimulationDto = { nature: saisie.nature, jour: null, typeRepasId: null, remplaceId: null, proposeId: null, mode: null,
    valeur: null, contingentId: null, denreeId: null, metsId: null };
  switch (saisie.nature) {
    case "presences": return { ...vide, mode: saisie.mode, valeur: nombre(saisie.valeur), contingentId: texte(saisie.contingentId) };
    case "remplacement": return { ...vide, remplaceId: texte(saisie.remplaceId), proposeId: texte(saisie.proposeId) };
    case "prix": return { ...vide, denreeId: texte(saisie.denreeId), valeur: nombre(saisie.valeur) };
    case "part": return { ...vide, metsId: texte(saisie.metsId), valeur: nombre(saisie.valeur) };
  }
}

export function versDemandeSimulation(demande: DemandeSimulation): DemandeSimulationDto {
  return { date: texte(demande.date), horizonJours: nombre(demande.horizonJours), variations: demande.variations.map(versVariationDto) };
}

export function versDemandeScenario(nouveau: NouveauScenario): DemandeScenarioDto {
  return { nom: nouveau.nom, ...versDemandeSimulation(nouveau.demande) };
}

export function versScenarioResume(dto: ScenarioResumeDto): ScenarioResume {
  return { id: dto.id, nom: dto.nom, du: dto.du, jours: dto.jours, variations: dto.variations, creePar: dto.creePar, creeLe: dto.creeLe };
}

function versVariationSimulee(dto: VariationSimuleeDto): VariationSimulee {
  return { rang: dto.rang, nature: dto.nature, repasTouches: dto.repasTouches, mode: dto.mode ?? null, valeur: dto.valeur ?? null,
    contingentId: dto.contingentId ?? null, remplaceId: dto.remplaceId ?? null, proposeId: dto.proposeId ?? null, denreeId: dto.denreeId ?? null, metsId: dto.metsId ?? null };
}

/** Simulation lue : listes absentes vides, noms et scénario absents nuls. */
export function versSimulation(dto: SimulationDto): Simulation {
  return { cycleId: dto.cycleId, version: dto.version, etat: dto.etat as EtatCycle, modifiable: dto.modifiable, du: dto.du, au: dto.au,
    jours: dto.jours, calculeLe: dto.calculeLe, montantsVisibles: dto.montantsVisibles, partiels: { ...dto.partiels },
    scenario: dto.scenario == null ? null : versScenarioResume(dto.scenario),
    indicateurs: (dto.indicateurs ?? []).map((indicateur) => ({ code: indicateur.code, reference: indicateur.reference,
      scenario: indicateur.scenario, ecart: indicateur.ecart, effets: (indicateur.effets ?? []).map((effet) => ({ ...effet })) })),
    mets: (dto.mets ?? []).map((mets) => ({ recetteId: mets.recetteId, nom: mets.nom ?? null, reference: mets.reference,
      scenario: mets.scenario })),
    denrees: (dto.denrees ?? []).map((denree) => ({ denreeId: denree.denreeId, nom: denree.nom ?? null, stock: denree.stock,
      besoinReference: denree.besoinReference, besoinScenario: denree.besoinScenario, achatReference: denree.achatReference,
      achatScenario: denree.achatScenario })),
    variations: (dto.variations ?? []).map(versVariationSimulee),
    facteurs: (dto.facteurs ?? []).map((facteur) => ({ code: facteur.code, valeur: facteur.valeur })),
    contingents: (dto.contingents ?? []).map((contingent) => ({ id: contingent.id, nom: contingent.nom })) };
}

export function versComparaison(dto: ComparaisonScenariosDto): ComparaisonScenarios {
  return { simulations: (dto.simulations ?? []).map(versSimulation) };
}
