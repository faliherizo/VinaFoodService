package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Set;

/** Résumé par courriel aux destinataires (sujets) qui viennent de recevoir des avis (VF-59, après l'émission). */
public record AviserParCourrielCommande(LocataireId locataire, Set<String> destinataires) {

    public AviserParCourrielCommande {
        Objects.requireNonNull(locataire, "locataire");
        destinataires = Set.copyOf(destinataires);
    }
}
