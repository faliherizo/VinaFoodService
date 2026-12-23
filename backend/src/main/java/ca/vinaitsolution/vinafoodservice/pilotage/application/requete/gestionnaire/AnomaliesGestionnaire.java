package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FiltrageAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AnomaliesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesPilotageVue;

import java.util.List;
import java.util.Objects;

/**
 * Anomalies lisibles par l'utilisateur (EF-63, maquette 24) : détectées à la lecture sur les jours examinés, filtrées par site, type
 * et état (sans état demandé : les anomalies ouvertes), de la plus grave à la moins grave, puis paginées ; avec le nombre
 * d'anomalies encore à examiner ; tous les détecteurs lisent dans une seule transaction en lecture seule (VF-34b, ADR 0163). Le
 * filtre est partagé avec l'export (VF-83).
 */
public class AnomaliesGestionnaire {

    private final FiltrageAnomalies filtrage;
    private final Horloge horloge;

    public AnomaliesGestionnaire(FiltrageAnomalies filtrage, Horloge horloge) {
        this.filtrage = Objects.requireNonNull(filtrage, "filtrage");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           sur un type, un état ou un
     *                                                                                               premier jour invalide
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si le site demandé n'a aucune
     *                                                                                               anomalie lisible
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; anomalies détectées sous les bornes de chaque détecteur ; une page de ≤ 100 anomalies")
    public AnomaliesPilotageVue traiter(AnomaliesRequete requete) {
        AnomaliesFiltreesVue filtrees = filtrage.filtrer(requete.locataire(),
                AnomaliesValidation.criteres(requete.filtres(), horloge.aujourdhui()));
        return new AnomaliesPilotageVue(page(filtrees.anomalies(), requete.pagination()), filtrees.criteres().depuis(),
                filtrees.aExaminer(), filtrees.sites(), filtrees.indisponibles());
    }

    private static Page<AnomalieVue> page(List<AnomalieVue> anomalies, Pagination pagination) {
        int debut = (int) Math.min(anomalies.size(), (long) pagination.decalage());
        int fin = Math.min(anomalies.size(), debut + pagination.taille());
        return new Page<>(anomalies.subList(debut, fin), pagination.page(), pagination.taille(), anomalies.size());
    }
}
