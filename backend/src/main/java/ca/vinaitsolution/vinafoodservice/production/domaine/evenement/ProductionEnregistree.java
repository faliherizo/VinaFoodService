package ca.vinaitsolution.vinafoodservice.production.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Des portions d'un mets ont été produites à un repas d'un site (VF-13) ; publié à chaque saisie ou correction du produit. Les
 * portions précédemment déclarées permettent à un abonné de ne sortir que la différence (sortie d'inventaire
 * {@code SORTIE_PRODUCTION}, module inventaire, à venir). Types du JDK seulement : aucun type du module ne traverse la frontière.
 */
public record ProductionEnregistree(LocataireId locataire, UUID productionId, Repas repas, UUID recetteId, BigDecimal portions,
                                    Optional<BigDecimal> portionsPrecedentes) implements EvenementDomaine {

    /** Site, jour et type de repas. */
    public record Repas(UUID siteId, LocalDate jour, UUID typeRepasId) {

        public Repas {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
        }
    }

    public ProductionEnregistree {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(productionId, "productionId");
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(portionsPrecedentes, "portionsPrecedentes");
    }
}
