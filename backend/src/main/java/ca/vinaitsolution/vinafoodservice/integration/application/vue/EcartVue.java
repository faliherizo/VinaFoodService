package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Constat expliqué de la comparaison de l'avis à la commande (EF-41, ADR 0104) : type, article commandé (code, denrée, format, quantité)
 * et article annoncé (code, quantité, lot et péremption annoncés), écart de quantité ; ce que la réception reprend comme pré-remplissage
 * (VF-53).
 */
public record EcartVue(String type, Optional<Commandee> commandee, Optional<Annoncee> annoncee, BigDecimal difference) {

    /** Ligne commandée qui fonde le constat. */
    public record Commandee(String codeProduit, String denree, String format, BigDecimal quantite) {
    }

    /** Ligne annoncée qui fonde le constat, avec le lot et la date de péremption que le fournisseur annonce. */
    public record Annoncee(String codeProduit, BigDecimal quantite, Optional<String> lot, Optional<LocalDate> peremption) {

        public Annoncee {
            Objects.requireNonNull(lot, "lot");
            Objects.requireNonNull(peremption, "peremption");
        }
    }

    public EcartVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(commandee, "commandee");
        Objects.requireNonNull(annoncee, "annoncee");
        Objects.requireNonNull(difference, "difference");
    }
}
