package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProfilDemonstrationVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionDemonstrationVue;

import java.util.List;
import java.util.Optional;

/**
 * Émetteur de sessions de démonstration (ADR 0018), en attendant le fournisseur d'identité du tenant (MT-02) : profils déclarés
 * en configuration, jeton frais pour l'un d'eux. N'existe qu'en profils local et test.
 */
public interface SessionsDemonstration {

    List<ProfilDemonstrationVue> profils();

    /** Session du profil de ce code ; vide si le code n'est pas déclaré. */
    Optional<SessionDemonstrationVue> ouvrir(String profil);
}
