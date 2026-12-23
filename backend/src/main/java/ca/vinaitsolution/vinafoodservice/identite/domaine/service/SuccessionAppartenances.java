package ca.vinaitsolution.vinafoodservice.identite.domaine.service;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Datation des appartenances d'un utilisateur (ADR 0201) : au plus une période en cours ; un changement la termine le jour même et en
 * ouvre une autre ce jour-là ; une période ouverte ce jour (ou plus tard) n'a pas encore couru et se corrige ou se retire sur place,
 * pour ne jamais laisser de période vide ni réécrire un jour passé.
 */
public final class SuccessionAppartenances {

    /** Écriture à faire dans l'historique de l'utilisateur. */
    public sealed interface Changement {

        /** Rien à écrire : même cible, ou aucune période en cours à terminer. */
        record Aucun() implements Changement {
        }

        /** Première période en cours. */
        record Ouverture(AppartenanceOrganisation ouverte) implements Changement {
        }

        /** La période en cours, qui n'a pas couru, change de cible. */
        record Correction(AppartenanceOrganisation corrigee) implements Changement {
        }

        /** La période en cours se termine ; la nouvelle commence le même jour. */
        record Succession(AppartenanceOrganisation terminee, AppartenanceOrganisation ouverte) implements Changement {
        }

        /** La période en cours se termine, sans suite. */
        record Terminaison(AppartenanceOrganisation terminee) implements Changement {
        }

        /** La période en cours, qui n'a pas couru, disparaît. */
        record Retrait(AppartenanceOrganisation retiree) implements Changement {
        }
    }

    private SuccessionAppartenances() {
    }

    /**
     * @param enCours  période en cours de l'utilisateur, s'il en a une
     * @param demandee nouvelle période, en cours depuis le jour du changement
     */
    public static Changement rattacher(Optional<AppartenanceOrganisation> enCours, AppartenanceOrganisation demandee) {
        if (!demandee.periode().estEnCours()) {
            throw new IllegalArgumentException("La période demandée doit être en cours");
        }
        if (enCours.isEmpty()) {
            return new Changement.Ouverture(demandee);
        }
        AppartenanceOrganisation actuelle = enCours.get();
        if (actuelle.cible().equals(demandee.cible())) {
            return new Changement.Aucun();
        }
        if (actuelle.periode().commenceAuPlusTot(demandee.periode().debut())) {
            return new Changement.Correction(actuelle.corrigee(demandee.cible()));
        }
        return new Changement.Succession(actuelle.termineeLe(demandee.periode().debut()), demandee);
    }

    /** Fin du rattachement ce jour : l'utilisateur n'appartient plus à aucune organisation à partir de ce jour. */
    public static Changement terminer(Optional<AppartenanceOrganisation> enCours, LocalDate jour) {
        Objects.requireNonNull(jour, "jour");
        return enCours.<Changement>map(actuelle -> actuelle.periode().commenceAuPlusTot(jour) ? new Changement.Retrait(actuelle)
                : new Changement.Terminaison(actuelle.termineeLe(jour))).orElseGet(Changement.Aucun::new);
    }
}
