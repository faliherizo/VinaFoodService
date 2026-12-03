package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.util.Optional;

/** Abonnement d'un tenant (MT-10 b, CA-5) : offre souscrite, s'il en a une, et licences nommées utilisées. */
public record AbonnementVue(Optional<OffreVue> offre, long licencesActives) {
}
