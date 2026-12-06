package ca.vinaitsolution.vinafoodservice.production.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une perte a été inscrite au registre (EF-46, EF-50), ou une perte a été corrigée par une nouvelle écriture qui la remplace
 * ({@code corrige}). Un abonné (inventaire, à venir) en tire un mouvement {@code PERTE} ; la nature d'un mouvement appartient au
 * module inventaire. Types du JDK seulement.
 */
public record PerteEnregistree(LocataireId locataire, UUID perteId, Lieu lieu, Objet objet, Classement classement,
                               Optional<UUID> corrige) implements EvenementDomaine {

    /** Site et jour. */
    public record Lieu(UUID siteId, LocalDate jour) {

        public Lieu {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
        }
    }

    /** {@code METS} (quantité en portions, sans unité) ou {@code DENREE} (dans l'unité principale de la denrée). */
    public record Objet(String nature, UUID id, BigDecimal quantite, Optional<UUID> uniteId) {

        public Objet {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(uniteId, "uniteId");
        }
    }

    /** Catégorie, cause et valeur au moment de l'écriture, si elle se calcule. */
    public record Classement(UUID categorieId, UUID causeId, Optional<BigDecimal> valeur) {

        public Classement {
            Objects.requireNonNull(categorieId, "categorieId");
            Objects.requireNonNull(causeId, "causeId");
            Objects.requireNonNull(valeur, "valeur");
        }
    }

    public PerteEnregistree {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(perteId, "perteId");
        Objects.requireNonNull(lieu, "lieu");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(classement, "classement");
        Objects.requireNonNull(corrige, "corrige");
    }
}
