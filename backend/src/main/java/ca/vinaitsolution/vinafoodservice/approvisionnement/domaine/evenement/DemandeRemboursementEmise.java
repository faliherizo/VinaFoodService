package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une réception attestée a des retours : la demande de remboursement est adressée au fournisseur (EF-40, ADR 0130). Elle se lit dans
 * le portail ; un avis part par la boîte d'envoi si le canal du fournisseur porte une adresse. Aucun montant ni ligne dans l'avis.
 */
public record DemandeRemboursementEmise(LocataireId locataire, UUID commande, String numero, Optional<String> courriel)
        implements EvenementDomaine {

    public DemandeRemboursementEmise {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(courriel, "courriel");
    }
}
