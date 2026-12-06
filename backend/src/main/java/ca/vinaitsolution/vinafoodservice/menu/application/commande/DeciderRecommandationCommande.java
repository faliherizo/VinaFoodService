package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Décision d'une personne sur une proposition (VF-19, ADR 0143), désignée par sa clé dans la lecture faite (stratégie, date et
 * horizon de la lecture), sur la version lue du cycle ; {@code decision} : ACCEPTEE ou REFUSEE ; un refus exige un motif.
 */
public record DeciderRecommandationCommande(LocataireId locataire, CycleId cycle, Choix choix, Optional<String> motif,
                                            VersionAgregat versionLue, Acteur auteur) {

    /** Proposition désignée, telle que lue, et la décision. */
    public record Choix(String strategie, String cle, String decision, Optional<LocalDate> date, Optional<Integer> horizonJours) {

        public Choix {
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(horizonJours, "horizonJours");
        }
    }

    public DeciderRecommandationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(choix, "choix");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
