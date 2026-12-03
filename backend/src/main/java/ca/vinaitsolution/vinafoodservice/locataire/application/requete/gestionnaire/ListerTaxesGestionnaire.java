package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerTaxesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;

import java.util.List;

/** Taxes de la plateforme, par rang d'application (MT-10 c). */
public class ListerTaxesGestionnaire {

    private final TaxeLecture lecture;

    public ListerTaxesGestionnaire(TaxeLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<TaxeVue> traiter(ListerTaxesRequete requete) {
        return lecture.toutes();
    }
}
