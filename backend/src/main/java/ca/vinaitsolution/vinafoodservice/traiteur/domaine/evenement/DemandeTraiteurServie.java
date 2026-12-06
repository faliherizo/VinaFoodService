package ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une demande de traiteur acceptée a été servie (EF-57, ADR 0145) : l'inventaire du site sort les articles de la proposition
 * ({@code SORTIE_TRAITEUR}). Le chef qui l'a servie est nommé par son sujet ; le résident n'y figure pas. Types du JDK seulement.
 */
public record DemandeTraiteurServie(LocataireId locataire, UUID demandeId, UUID siteId, List<ArticleServi> articles, Service service)
        implements EvenementDomaine {

    /** Article servi : rang dans la proposition, nature ({@code METS} en portions, {@code DENREE} dans son unité). */
    public record ArticleServi(int rang, String nature, UUID objetId, BigDecimal quantite, Optional<UUID> uniteId) {

        public ArticleServi {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(objetId, "objetId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(uniteId, "uniteId");
        }
    }

    /** Sujet du chef et instant du service. */
    public record Service(String par, Instant le) {

        public Service {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }
    }

    public DemandeTraiteurServie {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeId, "demandeId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(service, "service");
        articles = List.copyOf(articles);
    }
}
