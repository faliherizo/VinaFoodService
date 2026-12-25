package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Facteurs publiés d'un rapport (ADR 0104, 0128) : méthode d'attribution, jours de référence des coûts (version et prix), mets
 * servis sans coût et pertes non valorisées — ce qui rend un montant partiel —, repas dont la production, exclue des calculs par le
 * traitement d'une anomalie, est écartée (VF-39) ; jours de site dont les présences sont prévues faute de présences réelles (coût
 * par convive, VF-51, ADR 0179) ; nombre de tranches de prestataire lues avec attribution, 0 sans attribution (VF-98, ADR 0207).
 */
public record ExplicationVue(String methode, LocalDate referenceA, Optional<LocalDate> referenceB, Lacunes lacunes, int tranches) {

    public static final String SEQUENTIELLE = "SEQUENTIELLE";

    /** Mets servis sans coût, pertes sans valeur, repas écartés et jours de présences prévues. */
    public record Lacunes(int metsNonChiffres, int pertesNonValorisees, int repasExclus, int joursPresencesPrevues) {
    }

    public ExplicationVue {
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(referenceA, "referenceA");
        Objects.requireNonNull(referenceB, "referenceB");
        Objects.requireNonNull(lacunes, "lacunes");
    }

    /** Facteurs d'un rapport sans attribution au prestataire. */
    public ExplicationVue(String methode, LocalDate referenceA, Optional<LocalDate> referenceB, Lacunes lacunes) {
        this(methode, referenceA, referenceB, lacunes, 0);
    }
}
