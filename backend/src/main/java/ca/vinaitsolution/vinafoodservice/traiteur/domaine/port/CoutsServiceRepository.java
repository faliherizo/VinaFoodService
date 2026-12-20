package ca.vinaitsolution.vinafoodservice.traiteur.domaine.port;

import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;

/** Coûts de revient des services servis, en ajout seul : un par demande (ADR 0176). */
public interface CoutsServiceRepository {

    /**
     * Consigne le coût d'un service s'il ne l'est pas encore.
     *
     * @return vrai s'il vient d'être consigné ; faux si la demande avait déjà le sien (rien n'est écrit)
     */
    boolean consigner(CoutService cout);
}
