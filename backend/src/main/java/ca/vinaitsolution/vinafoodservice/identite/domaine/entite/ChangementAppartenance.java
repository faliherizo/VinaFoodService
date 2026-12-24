package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

/**
 * Écriture à faire dans l'historique des appartenances d'un utilisateur (ADR 0201), décidée par
 * {@code SuccessionAppartenances} et appliquée par le dépôt.
 */
public sealed interface ChangementAppartenance {

    /** Rien à écrire : même cible, ou aucune période en cours à terminer. */
    record Aucun() implements ChangementAppartenance {
    }

    /** Première période en cours. */
    record Ouverture(AppartenanceOrganisation ouverte) implements ChangementAppartenance {
    }

    /** La période en cours, qui n'a pas couru, change de cible. */
    record Correction(AppartenanceOrganisation corrigee) implements ChangementAppartenance {
    }

    /** La période en cours se termine ; la nouvelle commence le même jour. */
    record Succession(AppartenanceOrganisation terminee, AppartenanceOrganisation ouverte) implements ChangementAppartenance {
    }

    /** La période en cours se termine, sans suite. */
    record Terminaison(AppartenanceOrganisation terminee) implements ChangementAppartenance {
    }

    /** La période en cours, qui n'a pas couru, disparaît. */
    record Retrait(AppartenanceOrganisation retiree) implements ChangementAppartenance {
    }
}
