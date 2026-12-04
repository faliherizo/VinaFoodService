package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Facteur publié par une recommandation (ADR 0104) : sa source, le type déclaré s'il y en a un, un détail (nombre d'observations
 * ou description), sa valeur (contingents présents, ratio réel / prévu ou effet en pourcentage) et son effet en personnes.
 */
public record FacteurExplicatif(SourceFacteur source, Optional<UUID> typeId, String detail, BigDecimal valeur, int effet) {

    public FacteurExplicatif {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(typeId, "typeId");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(valeur, "valeur");
    }
}
