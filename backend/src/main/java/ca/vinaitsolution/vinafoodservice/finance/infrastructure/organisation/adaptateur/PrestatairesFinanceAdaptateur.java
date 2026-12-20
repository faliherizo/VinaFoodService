package ca.vinaitsolution.vinafoodservice.finance.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AffectationFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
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

    /** La fin d'une affectation est le premier jour qui n'est plus servi : la période s'arrête la veille. */
    @Override
    @ReferentielBorne
    public List<AffectationFinanceVue> affectations(LocataireId locataire, Exercice exercice) {
        PeriodeService entier = PeriodeService.exercice(exercice);
        return prestataires.affectations(locataire, exercice.du(), exercice.au()).stream()
                .flatMap(affectation -> entier.inter(affectation.debut(), affectation.fin().map(fin -> fin.minusDays(1)).orElse(exercice.au()))
                        .map(periode -> new AffectationFinanceVue(affectation.siteId(), affectation.prestataireId(), affectation.nom(), periode))
                        .stream())
                .toList();
    }
}
