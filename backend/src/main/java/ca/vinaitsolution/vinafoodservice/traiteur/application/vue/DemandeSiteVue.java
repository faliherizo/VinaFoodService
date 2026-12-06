package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.Optional;

/** Demande d'un site, avec le nom affiché du demandeur (vide si son compte n'existe plus). */
public record DemandeSiteVue(DemandeResumeVue demande, Optional<String> demandeur) {
}
