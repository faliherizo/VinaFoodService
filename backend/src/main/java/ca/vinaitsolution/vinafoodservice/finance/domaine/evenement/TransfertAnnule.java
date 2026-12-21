package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Un transfert en transit a été annulé et ses denrées sont revenues à l'inventaire de l'émetteur (VF-58, EF-54 ; ADR 0185) : publié
 * dans la transaction de l'annulation. Aucune charge interne n'a été ni ne sera inscrite. Le motif, texte libre, n'est pas publié.
 * Types neutres (JDK et commun).
 */
public record TransfertAnnule(LocataireId locataire, UUID transfert, String numero, Sites sites, BigDecimal valeur, Instant le)
        implements EvenementDomaine {

    /** Site émetteur, qui retrouve ses denrées, et site bénéficiaire. */
    public record Sites(UUID emetteur, UUID beneficiaire) {

        public Sites {
            Objects.requireNonNull(emetteur, "emetteur");
            Objects.requireNonNull(beneficiaire, "beneficiaire");
        }
    }

    public TransfertAnnule {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(transfert, "transfert");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(le, "le");
    }
}
