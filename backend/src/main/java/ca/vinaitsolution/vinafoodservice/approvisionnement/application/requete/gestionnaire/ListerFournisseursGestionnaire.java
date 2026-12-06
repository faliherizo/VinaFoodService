package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerFournisseursRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;

import java.util.List;

/** Fournisseurs à qui un site peut commander au jour : ceux de ses contrats non échus (VF-09 ; refus écrit pour les autres). */
public class ListerFournisseursGestionnaire {

    private final FournisseursApprovisionnement fournisseurs;
    private final SitesApprovisionnement sites;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public ListerFournisseursGestionnaire(FournisseursApprovisionnement fournisseurs, SitesApprovisionnement sites, PorteeUtilisateur portee,
                                          Horloge horloge) {
        this.fournisseurs = fournisseurs;
        this.sites = sites;
        this.portee = portee;
        this.horloge = horloge;
    }

    @ReferentielBorne
    public List<FournisseurVue> traiter(ListerFournisseursRequete requete) {
        if (!portee.autorise(PermissionApprovisionnement.LIRE.code(), requete.site().valeur().toString())
                || sites.site(requete.locataire(), requete.site()).isEmpty()) {
            throw new SiteIntrouvable();
        }
        return fournisseurs.desservant(requete.locataire(), requete.site(), requete.jour().orElseGet(horloge::aujourdhui));
    }
}
