package ca.vinaitsolution.vinafoodservice.finance.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Couche anticorruption vers le port publié des prestataires des sites (module organisation) : aucun de ses types ne traverse. */
@Component
public class PrestatairesFinanceAdaptateur implements PrestatairesFinance {

    private final PrestatairesSites prestataires;

    public PrestatairesFinanceAdaptateur(PrestatairesSites prestataires) {
        this.prestataires = prestataires;
    }

    @Override
    @ReferentielBorne
    public List<PrestataireSiteFinanceVue> prestataires(LocataireId locataire, LocalDate jour) {
        return prestataires.prestataires(locataire, jour).stream()
                .map(prestataire -> new PrestataireSiteFinanceVue(prestataire.siteId(), prestataire.prestataireId(), prestataire.nom()))
                .toList();
    }
}
