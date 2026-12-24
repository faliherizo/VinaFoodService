package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ResolutionPermissions;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudrePermissionsGestionnaire;
import org.springframework.stereotype.Component;

/**
 * Résolution des permissions pour la chaîne de sécurité commune (MT-07) ; utilisateur inconnu = aucune permission. L'appartenance
 * retenue est celle en vigueur au jour civil de l'horloge de la plateforme (ADR 0201).
 */
@Component
public class ResolutionPermissionsAdaptateur implements ResolutionPermissions {

    private final ResoudrePermissionsGestionnaire resolution;
    private final Horloge horloge;

    public ResolutionPermissionsAdaptateur(ResoudrePermissionsGestionnaire resolution, Horloge horloge) {
        this.resolution = resolution;
        this.horloge = horloge;
    }

    @Override
    public PermissionsEffectivesVue permissions(LocataireId locataire, String sujet) {
        return resolution.traiter(new ResoudrePermissionsRequete(locataire, sujet, horloge.aujourdhui()))
                .orElseGet(PermissionsEffectivesVue::aucune);
    }
}
