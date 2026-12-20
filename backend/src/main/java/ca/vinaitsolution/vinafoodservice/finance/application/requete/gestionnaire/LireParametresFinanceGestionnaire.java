package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

import java.util.Optional;

/** Paramètres financiers du tenant ; jamais enregistrés : aucun seuil, dollar canadien, version 0. */
public class LireParametresFinanceGestionnaire {

    static final ParametresFinanceVue PAR_DEFAUT = new ParametresFinanceVue(Optional.empty(), Devise.CAD.code(), 0);

    private final ParametresFinanceLecture parametres;

    public LireParametresFinanceGestionnaire(ParametresFinanceLecture parametres) {
        this.parametres = parametres;
    }

    public Optional<ParametresFinanceVue> traiter(LireParametresFinanceRequete requete) {
        return parametres.parametres(requete.locataire()).or(() -> Optional.of(PAR_DEFAUT));
    }
}
