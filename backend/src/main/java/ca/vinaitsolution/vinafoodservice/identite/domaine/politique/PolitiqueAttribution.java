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

    /**
     * Rôles liés à un groupe provisionné (VF-26) : ses membres les reçoivent, donc un membre du groupe qui les change se les
     * attribuerait à lui-même. Le retrait est refusé aussi : la règle ne dépend pas du sens du changement.
     */
    public static void verifierLiaisonGroupe(boolean demandeurMembreDuGroupe, Demandeur demandeur) {
        if (demandeurMembreDuGroupe && !demandeur.estAuDemarrage()) {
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
