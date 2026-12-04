package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Set;

/**
 * Protection des fonctions administratives d'un tenant (ENF-10, ADR 0111, module identite) : sans preuve de second facteur, une
 * session perd ses permissions administratives si le tenant l'exige. Appliquée à chaque requête de tenant.
 */
public interface ProtectionFonctionsAdministratives {

    /**
     * @param preuves méthodes {@code amr} et contextes {@code acrs} vérifiés de la session
     * @return les permissions que la session exerce réellement
     */
    PermissionsEffectivesVue proteger(LocataireId locataire, PermissionsEffectivesVue permissions, Set<String> preuves);
}
