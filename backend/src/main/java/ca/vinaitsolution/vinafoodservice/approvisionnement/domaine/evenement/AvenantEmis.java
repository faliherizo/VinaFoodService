package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Un avenant au bon envoyé vient d'être établi (VF-92, EF-37 ; ADR 0206) : il est renvoyé au fournisseur (avis au courriel du canal,
 * envoi par API) et l'engagement de la finance est recalculé (l'avenant est le fait qui l'écrit). Types neutres ; ni motif, ni ligne.
 */
public record AvenantEmis(LocataireId locataire, UUID commande, UUID avenant, int numero, Optional<String> courriel)
        implements EvenementDomaine {

    public AvenantEmis {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(avenant, "avenant");
        Objects.requireNonNull(courriel, "courriel");
    }
}
