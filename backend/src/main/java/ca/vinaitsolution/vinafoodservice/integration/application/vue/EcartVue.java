package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Constat expliqué de la comparaison de l'avis à la commande (EF-41, ADR 0104) : type, article commandé (code, denrée, format, quantité)
 * et article annoncé (code, quantité), écart de quantité ; ce que la réception peut reprendre comme pré-remplissage.
 */
public record EcartVue(String type, Optional<Commandee> commandee, Optional<Annoncee> annoncee, BigDecimal difference) {

    /** Ligne commandée qui fonde le constat. */
    public record Commandee(String codeProduit, String denree, String format, BigDecimal quantite) {
    }

    /** Ligne annoncée qui fonde le constat. */
    public record Annoncee(String codeProduit, BigDecimal quantite) {
    }

    public EcartVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(commandee, "commandee");
        Objects.requireNonNull(annoncee, "annoncee");
        Objects.requireNonNull(difference, "difference");
    }
}
