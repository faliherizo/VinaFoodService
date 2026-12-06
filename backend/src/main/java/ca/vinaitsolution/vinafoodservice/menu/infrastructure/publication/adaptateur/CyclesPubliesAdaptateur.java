package ca.vinaitsolution.vinafoodservice.menu.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CyclesPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CyclesSitePubliesVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cycles en validation par site : une requête agrégée, paramétrée, sous la RLS du tenant (index {@code cycle_menus_site_ix}). */
@Component
public class CyclesPubliesAdaptateur implements CyclesPublies {

    static final String EN_VALIDATION = "SELECT site_id, count(*) FROM menu.cycle_menus WHERE locataire_id = :locataire "
            + "AND site_id IN (:sites) AND etat = :etat GROUP BY site_id";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CyclesPubliesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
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
        List<?> lignes = entites.createNativeQuery(EN_VALIDATION).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(sites)).setParameter("etat", EtatCycle.EN_VALIDATION.name()).getResultList();
        return lignes.stream().map(CyclesPubliesAdaptateur::decompte).toList();
    }

    private static CyclesSitePubliesVue decompte(Object ligne) {
        Object[] colonnes = (Object[]) ligne;
        return new CyclesSitePubliesVue((UUID) colonnes[0], ((Number) colonnes[1]).longValue());
    }
}
