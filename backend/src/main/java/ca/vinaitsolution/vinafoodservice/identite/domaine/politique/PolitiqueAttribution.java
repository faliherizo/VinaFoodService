package ca.vinaitsolution.vinafoodservice.identite.domaine.politique;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AutoAttributionInterdite;

/**
 * Séparation des pouvoirs (ADR 0037) : un rôle est attribué par une autre personne. Seule exception, le démarrage du tenant :
 * l'administrateur initial encore seul utilisateur actif, sans quoi personne ne pourrait lui attribuer de rôle.
 */
public final class PolitiqueAttribution {

    private PolitiqueAttribution() {
    }

    public static void verifier(Utilisateur cible, Demandeur demandeur) {
        boolean versSoi = cible.identite().sujet().valeur().equals(demandeur.sujet());
        if (versSoi && !demandeur.estAuDemarrage()) {
            throw new AutoAttributionInterdite();
        }
    }

    /** Personne qui attribue, et ce que le démarrage du tenant lui permet. */
    public record Demandeur(String sujet, boolean administrateurInitial, long utilisateursActifs) {

        private static final int SEUL = 1;

        boolean estAuDemarrage() {
            return administrateurInitial && utilisateursActifs <= SEUL;
        }
    }
}
