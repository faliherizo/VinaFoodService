package ca.vinaitsolution.vinafoodservice.finance.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FraicheurComptableFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FraicheurComptableFinanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DonneesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié du connecteur financier (VF-27) : aucun type d'integration ne traverse. */
@Component
public class FraicheurComptableFinanceAdaptateur implements FraicheurComptableFinance {

    private final DonneesComptables donnees;

    public FraicheurComptableFinanceAdaptateur(DonneesComptables donnees) {
        this.donnees = donnees;
    }

    @Override
    public FraicheurComptableFinanceVue fraicheur(LocataireId locataire) {
        FraicheurComptableVue vue = donnees.fraicheur(locataire);
        return new FraicheurComptableFinanceVue(vue.connecteurActif(), vue.dernierChargement(), vue.dernierEchec(), vue.enRetard());
    }
}
