package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Demande telle que listée : site, besoin, état ({@code EtatDemandeTraiteur}), dernier message du chef, instant du dépôt et sujet du
 * demandeur (jamais rendu par l'API : il sert à nommer la personne à qui en a le droit), adresse d'avis consentie (rendue au seul
 * demandeur ; les autres n'en lisent que la présence, ADR 0171).
 */
public record DemandeResumeVue(UUID id, UUID siteId, BesoinVue besoin, String etat, Optional<String> message, Depot depot,
                               Optional<String> courrielAvis) {

    /** Sujet du demandeur et instant du dépôt. */
    public record Depot(String demandeur, Instant le) {
    }

    public DemandeResumeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(besoin, "besoin");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(depot, "depot");
        Objects.requireNonNull(courrielAvis, "courrielAvis");
    }
}
