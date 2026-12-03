package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;

import java.util.Optional;

/** Identité externe de la requête en cours. */
public interface ContexteIdentiteExterne {

    /** Vide pour un jeton qui ne vient pas du fournisseur d'un tenant (démonstration, plateforme). */
    Optional<IdentiteExterneVue> identite();

    /** La personne a-t-elle un compte rattaché dans l'application ? Vrai hors fournisseur de tenant. */
    boolean estRattachee();
}
