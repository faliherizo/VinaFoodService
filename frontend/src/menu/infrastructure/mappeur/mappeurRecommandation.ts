import type { EtatCycle } from "../../domaine/modele/Cycle";
import type {
  DecisionAPrendre, DecisionEnregistree, FacteurRecommandation, NatureDecision, Proposition, Recommandations, ReemploiIntrouvable,
} from "../../domaine/modele/Recommandation";
import type {
  DecisionDto, DemandeDecisionDto, FacteurRecommandationDto, PropositionDto, RecommandationsDto, ReemploiIntrouvableDto,
} from "../dto/RecommandationDto";

function versFacteurs(dtos: readonly FacteurRecommandationDto[] | null | undefined): readonly FacteurRecommandation[] {
  return (dtos ?? []).map((facteur) => ({ code: facteur.code, valeur: facteur.valeur }));
}

function versProposition(dto: PropositionDto): Proposition {
  return { cle: dto.cle, strategie: dto.strategie, jour: dto.jour, typeRepasId: dto.typeRepasId, date: dto.date,
    remplace: dto.remplace == null ? null : { recetteId: dto.remplace.recetteId, nom: dto.remplace.nom },
    propose: { recetteId: dto.propose.recetteId, nom: dto.propose.nom }, surplusId: dto.surplusId ?? null, datee: dto.datee,
    gain: dto.gain, facteurs: versFacteurs(dto.facteurs) };
}

function versIntrouvable(dto: ReemploiIntrouvableDto): ReemploiIntrouvable {
  return { surplusId: dto.surplusId, recetteId: dto.recetteId, nom: dto.nom, portions: dto.portions,
    congelerAvant: dto.congelerAvant ?? null, facteurs: versFacteurs(dto.facteurs) };
}

/** Recommandations lues : listes absentes vides, mets remplacé et surplus absents nuls. */
export function versRecommandations(dto: RecommandationsDto): Recommandations {
  return { cycleId: dto.cycleId, version: dto.version, etat: dto.etat as EtatCycle, modifiable: dto.modifiable, strategie: dto.strategie,
    strategies: [...(dto.strategies ?? [])], du: dto.du, au: dto.au, propositions: (dto.propositions ?? []).map(versProposition),
    introuvables: (dto.introuvables ?? []).map(versIntrouvable), facteurs: versFacteurs(dto.facteurs) };
}

/** Corps d'une décision : motif seulement pour un refus, date et horizon de la lecture (nuls s'ils n'étaient pas demandés). */
export function versDemandeDecision(decision: DecisionAPrendre): DemandeDecisionDto {
  const horizon = decision.demande.horizonJours.trim();
  return { strategie: decision.demande.strategie, cle: decision.cle, decision: decision.decision,
    motif: decision.decision === "REFUSEE" ? (decision.motif ?? "").trim() : null,
    date: decision.demande.date === "" ? null : decision.demande.date, horizonJours: horizon === "" ? null : Number(horizon) };
}

export function versDecision(dto: DecisionDto): DecisionEnregistree {
  return { id: dto.id, strategie: dto.strategie, decision: dto.decision as NatureDecision, jour: dto.jour, typeRepasId: dto.typeRepasId,
    date: dto.date, remplaceId: dto.remplaceId ?? null, remplaceNom: dto.remplaceNom ?? null, proposeId: dto.proposeId,
    proposeNom: dto.proposeNom ?? null, surplusId: dto.surplusId ?? null,
    motif: dto.motif ?? null, facteurs: versFacteurs(dto.facteurs), versionCycle: dto.versionCycle, decidePar: dto.decidePar,
    decideLe: dto.decideLe };
}
