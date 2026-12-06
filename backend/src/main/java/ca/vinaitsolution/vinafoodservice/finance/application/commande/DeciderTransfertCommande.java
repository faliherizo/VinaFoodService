package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.util.Optional;

/** Décision sur un transfert à approuver : approbation (et expédition), ou refus motivé. */
public record DeciderTransfertCommande(LocataireId locataire, TransfertId transfert, Decision decision, VersionAgregat versionLue,
                                       Acteur auteur) {

    /** Approbation, ou refus et son motif (exigé). */
    public record Decision(boolean estApprobation, Optional<String> motif) {

        public static Decision approbation() {
            return new Decision(true, Optional.empty());
        }

        public static Decision refus(Optional<String> motif) {
            return new Decision(false, motif);
        }
    }
}
