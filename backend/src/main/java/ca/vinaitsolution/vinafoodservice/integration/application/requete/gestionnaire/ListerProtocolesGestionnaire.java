package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;

/** Stratégies d'échange offertes au tenant, par code (une poignée, bornée par le code déployé). */
public class ListerProtocolesGestionnaire {

    private final ConnecteursDisponibles disponibles;
    private final PorteeEchanges portee;

    public ListerProtocolesGestionnaire(ConnecteursDisponibles disponibles, PorteeEchanges portee) {
        this.disponibles = disponibles;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<String> traiter(ListerProtocolesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return disponibles.codes();
    }
}
