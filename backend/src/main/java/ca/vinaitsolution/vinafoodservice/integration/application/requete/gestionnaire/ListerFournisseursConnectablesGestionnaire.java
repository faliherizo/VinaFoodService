package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerFournisseursConnectablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;

/** Fournisseurs du tenant, triés par code, pour choisir celui dont on règle le connecteur (référentiel borné de l'organisation). */
public class ListerFournisseursConnectablesGestionnaire {

    private final FournisseursConnectables fournisseurs;
    private final PorteeEchanges portee;

    public ListerFournisseursConnectablesGestionnaire(FournisseursConnectables fournisseurs, PorteeEchanges portee) {
        this.fournisseurs = fournisseurs;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<FournisseurConnectableVue> traiter(ListerFournisseursConnectablesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return fournisseurs.fournisseurs(requete.locataire());
    }
}
