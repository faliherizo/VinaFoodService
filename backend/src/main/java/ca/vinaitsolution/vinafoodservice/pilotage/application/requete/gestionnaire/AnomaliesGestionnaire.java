package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ResultatAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AnomaliesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Anomalies lisibles par l'utilisateur (EF-63, maquette 24) : détectées à la lecture sur les jours examinés, filtrées par site, type
 * et état (sans état demandé : les anomalies ouvertes), de la plus grave à la moins grave, puis paginées ; avec le nombre
 * d'anomalies encore à examiner ; tous les détecteurs lisent dans une seule transaction en lecture seule (VF-34b, ADR 0163). L'export
 * (VF-83) reprend le même filtre, sans pagination.
 */
public class AnomaliesGestionnaire {

    private final CalculAnomalies calcul;
    private final Horloge horloge;
    private final LectureUniquePilotage lecture;

    public AnomaliesGestionnaire(CalculAnomalies calcul, Horloge horloge, LectureUniquePilotage lecture) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur un type, un état ou un
     *                                                                                               premier jour invalide
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site demandé n'a aucune
     *                                                                                               anomalie lisible
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; anomalies détectées sous les bornes de chaque détecteur ; une page de ≤ 100 anomalies")
    public AnomaliesPilotageVue traiter(AnomaliesRequete requete) {
        AnomaliesFiltreesVue filtrees = filtrer(requete.locataire(), requete.filtres());
        return new AnomaliesPilotageVue(page(filtrees.anomalies(), requete.pagination()), filtrees.criteres().depuis(),
                filtrees.aExaminer(), filtrees.sites(), filtrees.indisponibles());
    }

    /**
     * Toutes les anomalies que la liste paginerait avec ces filtres, dans le même ordre : l'export (VF-83) reprend ce calcul tel
     * quel, si bien que la liste et le fichier suivent une seule règle de filtre et de portée.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur un type, un état ou un
     *                                                                                               premier jour invalide
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site demandé n'a aucune
     *                                                                                               anomalie lisible
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; anomalies détectées sous les bornes de chaque détecteur")
    public AnomaliesFiltreesVue filtrer(LocataireId locataire, AnomaliesRequete.Filtres filtres) {
        Optional<TypeAnomalie> type = filtres.type().map(saisi -> AnomaliesValidation.type("type", saisi));
        Optional<EtatAnomalie> etat = filtres.etat().map(saisi -> AnomaliesValidation.etat("etat", saisi));
        LocalDate depuis = AnomaliesValidation.depuis(filtres.depuis(), horloge.aujourdhui());
        ResultatAnomalies resultat = lecture.lire(() -> calcul.anomalies(locataire, filtres.site(), depuis));
        Predicate<AnomalieVue> retenue = vue -> type.map(vue.anomalie().type()::equals).orElse(true)
                && etat.map(vue.etat()::equals).orElseGet(() -> vue.etat().estOuverte());
        long aExaminer = resultat.anomalies().stream().filter(vue -> vue.etat() == EtatAnomalie.A_EXAMINER).count();
        return new AnomaliesFiltreesVue(new AnomaliesFiltreesVue.Criteres(filtres.site(), type, etat, depuis),
                resultat.anomalies().stream().filter(retenue).toList(), aExaminer, resultat.sites(), resultat.indisponibles());
    }

    private static Page<AnomalieVue> page(List<AnomalieVue> anomalies, Pagination pagination) {
        int debut = (int) Math.min(anomalies.size(), (long) pagination.decalage());
        int fin = Math.min(anomalies.size(), debut + pagination.taille());
        return new Page<>(anomalies.subList(debut, fin), pagination.page(), pagination.taille(), anomalies.size());
    }
}
