package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerTypesRepriseRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;

/** Types de données repris et colonnes de leur gabarit, dans leur rang (VF-29) : un par module cible, liste bornée par le logiciel. */
public class ListerTypesRepriseGestionnaire {

    private final CiblesReprise cibles;
    private final PorteeReprise portee;

    public ListerTypesRepriseGestionnaire(CiblesReprise cibles, PorteeReprise portee) {
        this.cibles = cibles;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<GabaritRepriseVue> traiter(ListerTypesRepriseRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return cibles.gabarits();
    }
}
