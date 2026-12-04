package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Déclaration d'un facteur de prévision sur un site (VF-16, CA-3). */
public record DeclarerFacteurCommande(LocataireId locataire, Declaration declaration) {

    /** Ce que la conseillère déclare : où, de quelle nature et de quel type, quand, avec quel effet et pourquoi. */
    public record Declaration(Optional<UUID> siteId, Type type, Optional<LocalDate> du, Optional<LocalDate> au,
                              Integer effetPourcentage, String description) {

        public Declaration {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }

    /** Nature (TRAVAUX ou EVENEMENT) et type choisi dans le catalogue de cette nature. */
    public record Type(String nature, Optional<UUID> typeId) {

        public Type {
            Objects.requireNonNull(typeId, "typeId");
        }
    }

    public DeclarerFacteurCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(declaration, "declaration");
    }
}
