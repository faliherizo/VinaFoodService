package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Une demande de crédit a été émise au fournisseur (EF-43 ; ADR 0147) : publiée dans la transaction de l'émission pour la suite
 * budgétaire (VF-22) et le connecteur financier (VF-27) ; aucun abonné aujourd'hui. Types neutres (JDK et commun).
 */
public record DemandeCreditEmise(LocataireId locataire, UUID demande, String numero, Destinataire destinataire, Somme somme, Instant emiseLe)
        implements EvenementDomaine {

    /** Fournisseur à qui la demande est adressée et site livré. */
    public record Destinataire(UUID fournisseur, UUID site) {

        public Destinataire {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(site, "site");
        }
    }

    /** Montant demandé, positif, et code ISO de sa devise. */
    public record Somme(BigDecimal montant, String devise) {

        public Somme {
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(devise, "devise");
        }
    }

    public DemandeCreditEmise {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(destinataire, "destinataire");
        Objects.requireNonNull(somme, "somme");
        Objects.requireNonNull(emiseLe, "emiseLe");
    }
}
