package ca.vinaitsolution.vinafoodservice.production.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Un surplus est disponible au réemploi (EF-45, séquence S6) jusqu'à sa date limite : le menu pourra le proposer dans les repas
 * suivants (EF-48, VF-19), les alertes le signaler (EF-47, VF-14). Types du JDK seulement.
 */
public record SurplusDisponible(LocataireId locataire, UUID surplusId, UUID siteId, UUID recetteId, BigDecimal portions,
                                LocalDate utiliserAuPlusTard) implements EvenementDomaine {

    public SurplusDisponible {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(surplusId, "surplusId");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
    }
}
