package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.RenduControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ExporterControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleCompletVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ExportFinanceVue;

import java.util.Objects;

/**
 * Export CSV du contrôle hebdomadaire des prix facturés (VF-41, EF-43) : toutes les lignes que l'écran paginerait, avec le même
 * filtre, la même portée et la même borne (au-delà de 300 factures, 422 plutôt qu'un fichier tronqué).
 */
public class ExporterControleGestionnaire {

    static final String CSV = "text/csv;charset=UTF-8";

    private final ControlerSemaineGestionnaire controle;
    private final RenduControlePrix rendu;

    public ExporterControleGestionnaire(ControlerSemaineGestionnaire controle, RenduControlePrix rendu) {
        this.controle = Objects.requireNonNull(controle, "controle");
        this.rendu = Objects.requireNonNull(rendu, "rendu");
    }

    @LectureComposeeBornee(borne = "celles du contrôle de la semaine : ≤ 300 factures")
    public ExportFinanceVue traiter(ExporterControleRequete requete) {
        ControleCompletVue calcule = controle.calculer(requete.locataire(), requete.semaine(), requete.filtre());
        return new ExportFinanceVue("controle-prix-" + calcule.semaine().code() + ".csv", CSV, rendu.csv(calcule, requete.langue()));
    }
}
