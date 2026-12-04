package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireInstallationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.util.Optional;

/** Un site et sa version courante (VF-01d) ; vide pour un site inconnu, d'un autre tenant ou hors de la portée de lecture. */
public class LireInstallationGestionnaire {

    private final InstallationLecture installations;
    private final Horloge horloge;
    private final PorteeUtilisateur portee;

    public LireInstallationGestionnaire(InstallationLecture installations, Horloge horloge, PorteeUtilisateur portee) {
        this.installations = installations;
        this.horloge = horloge;
        this.portee = portee;
    }

    public Optional<InstallationVue> traiter(LireInstallationRequete requete) {
        return installations.parIdentifiant(requete.locataire(), requete.installation(), horloge.aujourdhui())
                .filter(installation -> portee.autorise(PermissionOrganisation.LIRE.code(), installation.id().toString()));
    }
}
