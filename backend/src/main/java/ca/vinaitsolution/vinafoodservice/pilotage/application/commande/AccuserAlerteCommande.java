package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Accusé d'une alerte lisible par l'utilisateur (EF-47) : vue, ou traitée avec un motif. */
public record AccuserAlerteCommande(LocataireId locataire, Accuse accuse, Acteur auteur) {

    /** Clé et site de l'alerte, état (VUE ou TRAITEE) et motif, tels que saisis (absents : refusés sur le champ). */
    public record Accuse(Optional<String> cle, Optional<UUID> site, Optional<String> etat, Optional<String> motif) {

        public Accuse {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(motif, "motif");
        }
    }

    public AccuserAlerteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(accuse, "accuse");
        Objects.requireNonNull(auteur, "auteur");
    }
}
