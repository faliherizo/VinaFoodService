package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PasserellesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.List;

/** Codes des stratégies offertes vers le système comptable (VF-27), triés : lecture sur tout le tenant. */
public class ListerProtocolesComptablesGestionnaire {

    private final PasserellesComptables passerelles;
    private final PorteeEchanges portee;

    public ListerProtocolesComptablesGestionnaire(PasserellesComptables passerelles, PorteeEchanges portee) {
        this.passerelles = passerelles;
        this.portee = portee;
    }

    @ReferentielBorne
    public List<String> traiter(ListerProtocolesComptablesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return passerelles.codes();
    }
}
