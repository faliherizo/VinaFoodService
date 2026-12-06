package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Traitement d'une anomalie lisible par l'utilisateur (EF-63) : prise en charge, justifiée ou exclue des calculs avec un motif. */
public record TraiterAnomalieCommande(LocataireId locataire, Traitement traitement, Acteur auteur) {

    /** Clé et site de l'anomalie, décision et motif, tels que saisis (absents : refusés sur le champ). */
    public record Traitement(Optional<String> cle, Optional<UUID> site, Optional<String> decision, Optional<String> motif) {

        public Traitement {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(motif, "motif");
        }
    }

    public TraiterAnomalieCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(traitement, "traitement");
        Objects.requireNonNull(auteur, "auteur");
    }
}
