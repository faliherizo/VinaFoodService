package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Facteurs publiés d'un rapport (ADR 0104, 0128) : méthode d'attribution, jours de référence des coûts (version et prix), mets
 * servis sans coût et pertes non valorisées — ce qui rend un montant partiel —, repas dont la production, exclue des calculs par le
 * traitement d'une anomalie, est écartée (VF-39).
 */
public record ExplicationVue(String methode, LocalDate referenceA, Optional<LocalDate> referenceB, Lacunes lacunes) {

    public static final String SEQUENTIELLE = "SEQUENTIELLE";

    /** Mets servis sans coût, pertes sans valeur et repas écartés. */
    public record Lacunes(int metsNonChiffres, int pertesNonValorisees, int repasExclus) {
    }

    public ExplicationVue {
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(referenceA, "referenceA");
        Objects.requireNonNull(referenceB, "referenceB");
        Objects.requireNonNull(lacunes, "lacunes");
    }
}
