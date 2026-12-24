package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireParametresCoutRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategiesCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;

/** Stratégie du coût par convive du tenant et stratégies offertes (VF-89, ADR 0005), lues par projection (ADR 0003). */
public class LireParametresCoutGestionnaire {

    private final ParametresCoutLecture parametres;
    private final RegistreCoutConvive registre;

    public LireParametresCoutGestionnaire(ParametresCoutLecture parametres, RegistreCoutConvive registre) {
        this.parametres = parametres;
        this.registre = registre;
    }

    @LectureComposeeBornee(borne = "une ligne par tenant ; stratégies offertes par le logiciel")
    public StrategiesCoutVue traiter(LireParametresCoutRequete requete) {
        ParametresCoutVue retenue = parametres.parametres(requete.locataire());
        return new StrategiesCoutVue(retenue, registre.appliquee(retenue.strategie()).code(),
                registre.strategies().stream().map(PolitiqueCoutConvive::code).toList());
    }
}
