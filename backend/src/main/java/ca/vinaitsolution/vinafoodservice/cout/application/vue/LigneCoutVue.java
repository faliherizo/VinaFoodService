package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CauseSansCout;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne expliquée du coût d'une recette : rang, denrée (nom absent si le catalogue ne la connaît plus), quantité dans l'unité
 * principale, coût au cent ; sinon la cause de l'absence de coût. L'offre retenue est présente dès qu'une offre existe.
 */
public record LigneCoutVue(int rang, Denree denree, Optional<BigDecimal> cout, Optional<CauseSansCout> cause,
                           Optional<OffreRetenueVue> offre) {

    /** Denrée de la ligne, son nom, sa quantité et son unité principale (absentes si la denrée est inconnue ou inconvertible). */
    public record Denree(UUID id, Optional<String> nom, Optional<BigDecimal> quantite, Optional<UUID> unitePrincipaleId) {
    }
}
