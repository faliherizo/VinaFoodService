package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;

import java.time.LocalDate;
import java.util.List;

/** Couche anticorruption vers les affectations des prestataires aux sites (module organisation) : aucun de ses types ne traverse. */
public interface PrestatairesFinance {

    /** Prestataire affecté à chaque site ce jour-là ; un site sans prestataire est absent. */
    @ReferentielBorne
    List<PrestataireSiteFinanceVue> prestataires(LocataireId locataire, LocalDate jour);
}
