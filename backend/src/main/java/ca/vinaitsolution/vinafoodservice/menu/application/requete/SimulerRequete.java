package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Simuler un scénario sur un cycle sans rien écrire (VF-20, EF-28) : la période (date absente : aujourd'hui ; jours absents : 14) et
 * les variations saisies, dans leur ordre.
 */
public record SimulerRequete(LocataireId locataire, CycleId cycle, RecommanderRequete.Periode periode,
                             List<Variation> variations) {

    public SimulerRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(periode, "periode");
        variations = List.copyOf(variations);
    }

    /**
     * Une variation telle que saisie, validée par {@code VariationsValidation} : sa nature ({@code remplacement}, {@code presences},
     * {@code prix}, {@code part}) et les champs qu'elle exige — jour et type de repas (tous deux ou aucun), mets remplacé et proposé ;
     * mode et valeur, contingent facultatif ; denrée et pourcentage ; mets et pourcentage.
     */
    public record Variation(String nature, Repas repas, Mets mets, Valeur valeur) {
    }

    /** Repas visé d'un remplacement (jour du cycle et type de repas), facultatif. */
    public record Repas(Integer jour, UUID typeRepasId) {
    }

    /** Mets remplacé et proposé d'un remplacement, mets d'une part. */
    public record Mets(UUID remplaceId, UUID proposeId, UUID metsId) {
    }

    /** Mode et valeur ; contingent d'une variation des présences ; denrée d'une variation de prix. */
    public record Valeur(String mode, BigDecimal valeur, UUID contingentId, UUID denreeId) {
    }
}
