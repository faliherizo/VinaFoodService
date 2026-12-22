package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Suivre le nombre de mes avis non lus jusqu'à l'expiration de ma session (VF-77, ADR 0194). */
public record SuivreAvisNonLusRequete(LocataireId locataire, Acteur lecteur, Optional<Instant> expiration) {

    public SuivreAvisNonLusRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(lecteur, "lecteur");
        Objects.requireNonNull(expiration, "expiration");
    }
}
