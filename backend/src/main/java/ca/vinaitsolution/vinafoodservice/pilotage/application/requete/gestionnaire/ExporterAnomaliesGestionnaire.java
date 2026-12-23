package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FiltrageAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AnomaliesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ExportAnomaliesTropVaste;

import java.util.Objects;

/**
 * Export CSV des anomalies de saisie (VF-83, EF-63 ; hypothèse de travail sur Q-39) : toutes les anomalies que la liste paginerait,
 * avec les mêmes filtres, la même portée et le même ordre ; au-delà de {@value #LIGNES_MAX} anomalies, refus explicite plutôt qu'un
 * fichier tronqué. Le calcul est lu dans une seule transaction en lecture seule, mis en forme hors de celle-ci.
 */
public class ExporterAnomaliesGestionnaire {

    public static final int LIGNES_MAX = 5_000;
    static final String CSV = "text/csv;charset=UTF-8";

    private final FiltrageAnomalies filtrage;
    private final Horloge horloge;
    private final RenduAnomalies rendu;

    public ExporterAnomaliesGestionnaire(FiltrageAnomalies filtrage, Horloge horloge, RenduAnomalies rendu) {
        this.filtrage = Objects.requireNonNull(filtrage, "filtrage");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.rendu = Objects.requireNonNull(rendu, "rendu");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur un filtre invalide
     * @throws ExportAnomaliesTropVaste au-delà de {@value #LIGNES_MAX} anomalies retenues
     */
    @LectureComposeeBornee(borne = "celles de la liste des anomalies ; ≤ 5 000 anomalies exportées")
    public ExportVue traiter(ExporterAnomaliesRequete requete) {
        AnomaliesFiltreesVue filtrees = filtrage.filtrer(requete.locataire(),
                AnomaliesValidation.criteres(requete.filtres(), horloge.aujourdhui()));
        if (filtrees.anomalies().size() > LIGNES_MAX) {
            throw new ExportAnomaliesTropVaste();
        }
        return new ExportVue("anomalies-" + filtrees.criteres().depuis() + ".csv", CSV, rendu.csv(filtrees, requete.langue()));
    }
}
