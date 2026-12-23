package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Filtre des anomalies lisibles (EF-63, maquette 24), commun à la liste et à l'export (VF-83) : sur des critères déjà validés,
 * détection à la lecture sur les jours examinés dans une seule transaction en lecture seule (VF-34b, ADR 0163), puis filtre par type
 * et état (sans état demandé : les anomalies ouvertes), dans l'ordre de gravité ; avec le nombre d'anomalies encore à examiner. La
 * liste et le fichier suivent ainsi une seule règle de filtre et de portée (ADR 0101).
 */
public class FiltrageAnomalies {

    private final CalculAnomalies calcul;
    private final LectureUniquePilotage lecture;

    public FiltrageAnomalies(CalculAnomalies calcul, LectureUniquePilotage lecture) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site demandé n'a aucune
     *                                                                                               anomalie lisible
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; anomalies détectées sous les bornes de chaque détecteur")
    public AnomaliesFiltreesVue filtrer(LocataireId locataire, AnomaliesFiltreesVue.Criteres criteres) {
        ResultatAnomalies resultat = lecture.lire(() -> calcul.anomalies(locataire, criteres.site(), criteres.depuis()));
        Predicate<AnomalieVue> retenue = vue -> criteres.type().map(vue.anomalie().type()::equals).orElse(true)
                && criteres.etat().map(vue.etat()::equals).orElseGet(() -> vue.etat().estOuverte());
        long aExaminer = resultat.anomalies().stream().filter(vue -> vue.etat() == EtatAnomalie.A_EXAMINER).count();
        return new AnomaliesFiltreesVue(criteres, resultat.anomalies().stream().filter(retenue).toList(), aExaminer, resultat.sites(),
                resultat.indisponibles());
    }
}
