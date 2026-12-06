package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ReferencesPilotageRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ReferencesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;

import java.util.Arrays;
import java.util.Objects;

/** Sites lisibles et axes ouverts (l'organisation pour le tenant entier seulement) ; au plus les 200 sites du tenant. */
public class ReferencesPilotageGestionnaire {

    private final PorteePilotage portee;

    public ReferencesPilotageGestionnaire(PorteePilotage portee) {
        this.portee = Objects.requireNonNull(portee, "portee");
    }

    @ReferentielBorne
    public ReferencesPilotageVue traiter(ReferencesPilotageRequete requete) {
        boolean entiere = portee.organisationEntiere();
        return new ReferencesPilotageVue(portee.lisibles(requete.locataire()), entiere, Arrays.stream(AxeConsolidation.values())
                .filter(axe -> entiere || !axe.exigeLeTenantEntier()).toList());
    }
}
