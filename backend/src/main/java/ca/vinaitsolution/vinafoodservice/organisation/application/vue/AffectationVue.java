package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.EtatAffectation;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Affectation d'un partenaire à un site, avec son état au jour de la lecture ; {@code ouverte} tant qu'aucune fin n'est fixée
 * (seule une affectation ouverte se termine).
 */
public record AffectationVue(UUID id, UUID installationId, LocalDate debut, Optional<LocalDate> fin, EtatAffectation etat) {

    public boolean estOuverte() {
        return fin.isEmpty();
    }
}
