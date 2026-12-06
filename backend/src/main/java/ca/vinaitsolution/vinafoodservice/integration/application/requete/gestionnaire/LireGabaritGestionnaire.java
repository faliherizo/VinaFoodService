package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.port.RenduReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireGabaritRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.CiblesReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Optional;

/** Gabarit CSV d'un type de données, à remplir puis déposer (VF-29) ; vide si aucun module ne reprend ce type. */
public class LireGabaritGestionnaire {

    private final CiblesReprise cibles;
    private final RenduReprise rendu;
    private final PorteeReprise portee;

    public LireGabaritGestionnaire(CiblesReprise cibles, RenduReprise rendu, PorteeReprise portee) {
        this.cibles = cibles;
        this.rendu = rendu;
        this.portee = portee;
    }

    public Optional<FichierRepriseVue> traiter(LireGabaritRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return cibles.cible(requete.type()).map(cible -> rendu.gabarit(cible.gabarit(), requete.langue()));
    }
}
