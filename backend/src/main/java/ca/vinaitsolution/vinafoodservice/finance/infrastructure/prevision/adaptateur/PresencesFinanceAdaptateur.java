package ca.vinaitsolution.vinafoodservice.finance.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PresencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le port publié des présences prévues (module prevision) : la semaine, repas par repas. */
@Component
public class PresencesFinanceAdaptateur implements PresencesFinance {

    private final PrevisionsPubliees previsions;

    public PresencesFinanceAdaptateur(PrevisionsPubliees previsions) {
        this.previsions = previsions;
    }

    @Override
    public List<CalculPrevisionnel.RepasPrevu> presences(LocataireId locataire, SiteId site, SemaineIso semaine) {
        return previsions.presencesPrevues(locataire, site.valeur().toString(), semaine.du(), semaine.au()).repas().stream()
                .map(repas -> new CalculPrevisionnel.RepasPrevu(repas.jour(), repas.typeRepasId(), repas.presences())).toList();
    }
}
