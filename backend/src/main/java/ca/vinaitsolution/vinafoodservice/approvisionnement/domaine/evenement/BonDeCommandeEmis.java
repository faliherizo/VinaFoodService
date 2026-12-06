package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une commande vient d'être validée et son bon envoyé au fournisseur (EF-37, ADR 0122) : il est lisible dans le portail, et un avis
 * part par la boîte d'envoi si le canal du fournisseur porte une adresse. Types neutres ; aucune ligne ni montant.
 */
public record BonDeCommandeEmis(LocataireId locataire, UUID commande, Optional<String> courriel) implements EvenementDomaine {

    public BonDeCommandeEmis {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(courriel, "courriel");
    }
}
