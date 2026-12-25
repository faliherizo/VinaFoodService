package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une commande dont le bon avait été émis vient d'être annulée (VF-92, EF-37, EF-51 ; ADR 0206) : l'engagement de la finance tombe
 * (l'annulation est le fait qui l'écrit), et un avis part au courriel du canal du fournisseur s'il en a un. Types neutres ; ni motif,
 * ni ligne, ni montant.
 */
public record CommandeAnnulee(LocataireId locataire, UUID commande, UUID annulation, Optional<String> courriel) implements EvenementDomaine {

    public CommandeAnnulee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(annulation, "annulation");
        Objects.requireNonNull(courriel, "courriel");
    }
}
