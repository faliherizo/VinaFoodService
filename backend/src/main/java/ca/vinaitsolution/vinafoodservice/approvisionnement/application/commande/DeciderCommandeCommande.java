package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Décision sur une commande soumise : validation et envoi du bon, ou retour au chef avec un commentaire. */
public record DeciderCommandeCommande(LocataireId locataire, CommandeId commande, Decision decision, VersionAgregat versionLue,
                                      Acteur auteur) {

    /** Validation, ou retour et son commentaire (exigé). */
    public record Decision(boolean estValidation, Optional<String> commentaire) {

        public static Decision validation() {
            return new Decision(true, Optional.empty());
        }

        public static Decision retour(Optional<String> commentaire) {
            return new Decision(false, commentaire);
        }
    }
}
