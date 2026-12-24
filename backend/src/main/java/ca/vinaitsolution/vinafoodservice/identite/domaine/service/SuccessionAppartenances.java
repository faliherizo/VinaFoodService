package ca.vinaitsolution.vinafoodservice.identite.domaine.service;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Datation des appartenances d'un utilisateur (ADR 0201) : au plus une période en cours ; un changement la termine le jour même et en
 * ouvre une autre ce jour-là ; une période ouverte ce jour (ou plus tard) n'a pas encore couru et se corrige ou se retire sur place,
 * pour ne jamais laisser de période vide ni réécrire un jour passé.
 */
public final class SuccessionAppartenances {

    private SuccessionAppartenances() {
    }

    /**
     * @param enCours  période en cours de l'utilisateur, s'il en a une
     * @param demandee nouvelle période, en cours depuis le jour du changement
     */
    public static ChangementAppartenance rattacher(Optional<AppartenanceOrganisation> enCours, AppartenanceOrganisation demandee) {
        if (!demandee.periode().estEnCours()) {
            throw new IllegalArgumentException("La période demandée doit être en cours");
        }
        if (enCours.isEmpty()) {
            return new ChangementAppartenance.Ouverture(demandee);
        }
        AppartenanceOrganisation actuelle = enCours.get();
        if (actuelle.cible().equals(demandee.cible())) {
            return new ChangementAppartenance.Aucun();
        }
        if (actuelle.periode().commenceAuPlusTot(demandee.periode().debut())) {
            return new ChangementAppartenance.Correction(actuelle.corrigee(demandee.cible()));
        }
        return new ChangementAppartenance.Succession(actuelle.termineeLe(demandee.periode().debut()), demandee);
    }

    /** Fin du rattachement ce jour : l'utilisateur n'appartient plus à aucune organisation à partir de ce jour. */
    public static ChangementAppartenance terminer(Optional<AppartenanceOrganisation> enCours, LocalDate jour) {
        Objects.requireNonNull(jour, "jour");
        return enCours.<ChangementAppartenance>map(actuelle -> actuelle.periode().commenceAuPlusTot(jour) ? new ChangementAppartenance.Retrait(actuelle)
                : new ChangementAppartenance.Terminaison(actuelle.termineeLe(jour))).orElseGet(ChangementAppartenance.Aucun::new);
    }
}
