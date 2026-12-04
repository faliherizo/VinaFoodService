package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerLieuxStockageRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.util.List;

/** Lieux de stockage d'un site ; un site d'un autre tenant ou hors de la portée de l'utilisateur répond 404 (MT-03 CA-6, MT-07 CA-2). */
public class ListerLieuxStockageGestionnaire {

    private final InstallationLecture installations;
    private final Horloge horloge;
    private final PorteeUtilisateur portee;

    public ListerLieuxStockageGestionnaire(InstallationLecture installations, Horloge horloge, PorteeUtilisateur portee) {
        this.installations = installations;
        this.horloge = horloge;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<LieuStockageVue> traiter(ListerLieuxStockageRequete requete) {
        installations.parIdentifiant(requete.locataire(), requete.installation(), horloge.aujourdhui())
                .filter(installation -> portee.autorise(PermissionOrganisation.LIRE.code(), installation.id().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        return installations.lieuxStockage(requete.locataire(), requete.installation());
    }
}
