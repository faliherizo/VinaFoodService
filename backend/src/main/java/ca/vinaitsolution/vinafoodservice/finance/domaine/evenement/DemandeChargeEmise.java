package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Une demande de charge (sous-facturation) a été émise au fournisseur (EF-43 ; ADR 0147) : même forme et même publication que
 * {@link DemandeCreditEmise}, pour la suite budgétaire (VF-22) et le connecteur financier (VF-27).
 */
public record DemandeChargeEmise(LocataireId locataire, UUID demande, String numero, DemandeCreditEmise.Destinataire destinataire,
                                 DemandeCreditEmise.Somme somme, Instant emiseLe) implements EvenementDomaine {

    public DemandeChargeEmise {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(destinataire, "destinataire");
        Objects.requireNonNull(somme, "somme");
        Objects.requireNonNull(emiseLe, "emiseLe");
    }
}
