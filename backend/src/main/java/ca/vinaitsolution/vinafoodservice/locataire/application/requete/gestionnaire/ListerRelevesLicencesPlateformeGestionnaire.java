package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerRelevesLicencesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;

import java.util.Optional;

/**
 * Historique des licences d'un tenant désigné par la console de la plateforme (ENF-16, CA-6) : absent si le registre ne le connaît
 * pas ; sinon lu dans la portée de ce tenant, jamais en portée plateforme (ADR 0114).
 */
public class ListerRelevesLicencesPlateformeGestionnaire {

    private final LocataireLecture registre;
    private final ReleveLicencesLecture lecture;

    public ListerRelevesLicencesPlateformeGestionnaire(LocataireLecture registre, ReleveLicencesLecture lecture) {
        this.registre = registre;
        this.lecture = lecture;
    }

    public Optional<Page<ReleveLicencesVue>> traiter(ListerRelevesLicencesRequete requete) {
        IntervalleReleves intervalle = new IntervalleReleves(requete.du(), requete.au());
        return registre.parIdentifiant(requete.locataire())
                .map(inscrit -> lecture.releves(requete.locataire(), intervalle, requete.pagination()));
    }
}
