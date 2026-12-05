package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Optional;

/** Décision de la gestion de contrats sur un cycle soumis : approbation, ou retour avec un commentaire. */
public record DeciderCycleCommande(LocataireId locataire, CycleId cycle, Decision decision, VersionAgregat versionLue, Acteur auteur) {

    /** Approbation, ou retour et son commentaire (exigé). */
    public record Decision(boolean estApprobation, Optional<String> commentaire) {

        public static Decision approbation() {
            return new Decision(true, Optional.empty());
        }

        public static Decision retour(Optional<String> commentaire) {
            return new Decision(false, commentaire);
        }
    }
}
