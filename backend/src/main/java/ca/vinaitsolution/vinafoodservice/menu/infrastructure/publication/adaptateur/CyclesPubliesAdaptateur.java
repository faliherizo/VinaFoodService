package ca.vinaitsolution.vinafoodservice.menu.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CyclesPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CyclesSitePubliesVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cycles en validation par site : une requête agrégée, paramétrée, sous la RLS du tenant (index {@code cycle_menus_site_ix}). */
@Component
public class CyclesPubliesAdaptateur implements CyclesPublies {

    private final CycleMenusDepot depot;
    private final PorteeLocataire portee;

    public CyclesPubliesAdaptateur(CycleMenusDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public List<CyclesSitePubliesVue> enValidation(LocataireId locataire, Set<UUID> sites) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par décompte des cycles");
        }
        if (sites.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.decomptes(locataire.valeur(), sites, EtatCycle.EN_VALIDATION.name());
    }
}
