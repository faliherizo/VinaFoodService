package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAbonnementsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAbonnementsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;

import java.util.Objects;

/** Mon abonnement aux alertes et, site par site, les types que je peux suivre (VF-50). */
public class LireMesAbonnementsGestionnaire {

    private final CalculAlertes calcul;
    private final AbonnementsAlertesRepository abonnements;

    public LireMesAbonnementsGestionnaire(CalculAlertes calcul, AbonnementsAlertesRepository abonnements) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.abonnements = Objects.requireNonNull(abonnements, "abonnements");
    }

    @LectureComposeeBornee(borne = "≤ 200 sites lisibles ; ≤ 50 cibles")
    public MesAbonnementsVue traiter(MesAbonnementsRequete requete) {
        return new MesAbonnementsVue(abonnements.charger(requete.locataire(), Abonne.utilisateur(requete.lecteur())).cibles(),
                calcul.lisibilite(requete.locataire()));
    }
}
