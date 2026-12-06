package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SitesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerObjetsInternesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;

/**
 * Objets qu'un code comptable peut désigner (VF-27) : les sites pour un centre de coûts, les fournisseurs partenaires pour un
 * fournisseur ; aucun pour un article (la denrée se cherche au catalogue). Lecture sur tout le tenant, référentiels bornés.
 */
public class ListerObjetsInternesGestionnaire {

    private final SitesComptables sites;
    private final FournisseursConnectables fournisseurs;
    private final PorteeEchanges portee;

    public ListerObjetsInternesGestionnaire(SitesComptables sites, FournisseursConnectables fournisseurs, PorteeEchanges portee) {
        this.sites = sites;
        this.fournisseurs = fournisseurs;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<ObjetInterneVue> traiter(ListerObjetsInternesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return switch (requete.type()) {
            case CENTRE_COUTS -> sites.sites(requete.locataire());
            case FOURNISSEUR -> fournisseurs.fournisseurs(requete.locataire()).stream()
                    .map(fournisseur -> new ObjetInterneVue(fournisseur.id(), fournisseur.code(), fournisseur.nom())).toList();
            case ARTICLE -> List.of();
        };
    }
}
