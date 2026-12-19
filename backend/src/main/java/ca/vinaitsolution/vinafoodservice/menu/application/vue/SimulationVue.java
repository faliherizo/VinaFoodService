package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Simulation d'un scénario, expliquée (VF-20, EF-28, EF-64 ; ADR 0104, 0151) : le contexte du calcul, chaque indicateur (référence,
 * scénario, écart et effet de chaque variation), les portions de chaque mets, le besoin et l'achat de chaque denrée, les variations
 * appliquées, les facteurs d'ensemble et les contingents présents sur la période (VF-42 : ceux dont les présences peuvent varier).
 * Les montants n'y sont que pour qui peut lire les coûts du site.
 */
public record SimulationVue(Contexte contexte, List<IndicateurSimule> indicateurs, List<MetsSimule> mets, List<DenreeSimulee> denrees,
                            List<VariationSimulee> variations, List<Facteur> facteurs, List<ContingentSimule> contingents) {

    public SimulationVue {
        Objects.requireNonNull(contexte, "contexte");
        indicateurs = List.copyOf(indicateurs);
        mets = List.copyOf(mets);
        denrees = List.copyOf(denrees);
        variations = List.copyOf(variations);
        facteurs = List.copyOf(facteurs);
        contingents = List.copyOf(contingents);
    }

    /** Contingent présent sur la période (rotations de la prévision), avec son nom. */
    public record ContingentSimule(UUID id, String nom) {

        public ContingentSimule {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Cycle, période, instant du calcul, montants visibles, caractère partiel et scénario enregistré (absent : simulation libre). */
    public record Contexte(CycleSimule cycle, Horizon periode, Instant calculeLe, boolean montantsVisibles, Partiels partiels,
                           Optional<ScenarioResumeVue> scenario) {

        public Contexte {
            Objects.requireNonNull(cycle, "cycle");
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(calculeLe, "calculeLe");
            Objects.requireNonNull(partiels, "partiels");
            Objects.requireNonNull(scenario, "scenario");
        }
    }

    /** Identifiant, version, état du cycle et s'il se modifie encore (un scénario ne s'applique qu'à un cycle modifiable). */
    public record CycleSimule(UUID id, long version, String etat, boolean modifiable) {
    }

    /** Coût et achats partiels (un minimum), à la référence et au scénario. */
    public record Partiels(boolean coutReference, boolean coutScenario, boolean achatsReference, boolean achatsScenario) {
    }

    /** Un indicateur : code, valeurs de référence et du scénario, écart, et l'effet de chaque variation dans son ordre. */
    public record IndicateurSimule(String code, BigDecimal reference, BigDecimal scenario, BigDecimal ecart, List<EffetSimule> effets) {

        public IndicateurSimule {
            effets = List.copyOf(effets);
        }
    }

    /** Effet d'une variation sur un indicateur. */
    public record EffetSimule(int rang, String nature, BigDecimal effet) {
    }

    /** Portions d'un mets à la référence et au scénario ; nom absent pour un mets sans version active. */
    public record MetsSimule(UUID recetteId, Optional<String> nom, BigDecimal reference, BigDecimal scenario) {
    }

    /** Une denrée : nom et unité principale (absents si inconnus), stock théorique, besoin et achat à la référence et au scénario. */
    public record DenreeSimulee(UUID denreeId, Optional<String> nom, Optional<UUID> unitePrincipaleId, BigDecimal stock,
                                Besoins reference, Besoins scenario) {
    }

    /** Besoin et achat requis au-delà du stock. */
    public record Besoins(BigDecimal besoin, BigDecimal achat) {
    }

    /** Une variation appliquée : rang, nature, repas touchés et paramètres. */
    public record VariationSimulee(int rang, String nature, int repasTouches, ParametresVariation parametres) {
    }

    /** Paramètres d'une variation, selon sa nature (les autres sont absents). */
    public record ParametresVariation(Optional<Integer> jour, Optional<UUID> typeRepasId, Optional<UUID> remplaceId,
                                      Optional<UUID> proposeId, Optional<String> mode, Optional<BigDecimal> valeur,
                                      Optional<UUID> contingentId, Optional<UUID> denreeId, Optional<UUID> metsId) {
    }
}
