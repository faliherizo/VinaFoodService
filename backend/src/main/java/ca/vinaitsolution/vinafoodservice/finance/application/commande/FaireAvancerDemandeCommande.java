package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;

import java.util.Objects;
import java.util.Optional;

/** Transition d'une demande sur la version lue : émission, réponse du fournisseur (acceptée, ou refusée avec motif) ou règlement. */
public record FaireAvancerDemandeCommande(LocataireId locataire, DemandeId demande, Transition transition, VersionAgregat versionLue,
                                          Acteur auteur) {

    /** Les trois transitions d'une demande après sa préparation. */
    public enum Etape { EMETTRE, REPONDRE, REGLER }

    /** Étape, et pour une réponse : acceptée ou non (absente si la saisie manque) et motif d'un refus. */
    public record Transition(Etape etape, Optional<Boolean> acceptee, Optional<String> motif) {

        public Transition {
            Objects.requireNonNull(etape, "etape");
            Objects.requireNonNull(acceptee, "acceptee");
            Objects.requireNonNull(motif, "motif");
        }

        public static Transition emission() {
            return new Transition(Etape.EMETTRE, Optional.empty(), Optional.empty());
        }

        public static Transition reponse(Optional<Boolean> acceptee, Optional<String> motif) {
            return new Transition(Etape.REPONDRE, acceptee, motif);
        }

        public static Transition reglement() {
            return new Transition(Etape.REGLER, Optional.empty(), Optional.empty());
        }
    }

    public FaireAvancerDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(transition, "transition");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
