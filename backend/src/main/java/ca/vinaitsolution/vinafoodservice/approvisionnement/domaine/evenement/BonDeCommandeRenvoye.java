package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Le bon en échec d'envoi est renvoyé sur ses seuls canaux en échec (VF-92, EF-37 ; ADR 0206) : un nouvel avis au courriel donné
 * (bon ou avenant selon le numéro d'avenant courant), et la relance de l'envoi par API si {@code parApi}. Types neutres.
 */
public record BonDeCommandeRenvoye(LocataireId locataire, UUID commande, int avenant, Optional<String> courriel, boolean parApi)
        implements EvenementDomaine {

    public BonDeCommandeRenvoye {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(courriel, "courriel");
    }
}
