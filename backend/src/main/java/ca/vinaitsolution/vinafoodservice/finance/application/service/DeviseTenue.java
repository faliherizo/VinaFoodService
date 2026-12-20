package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

import java.util.Objects;

/** Devise de tenue du tenant (ADR 0172), lue dans ses paramètres financiers ; le dollar canadien s'ils n'ont jamais été enregistrés. */
public final class DeviseTenue {

    private final ParametresFinanceLecture parametres;

    public DeviseTenue(ParametresFinanceLecture parametres) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
    }

    public Devise de(LocataireId locataire) {
        return parametres.parametres(locataire).map(ParametresFinanceVue::deviseTenue).map(Devise::new).orElse(Devise.CAD);
    }
}
