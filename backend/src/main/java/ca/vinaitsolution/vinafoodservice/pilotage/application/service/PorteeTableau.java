package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccesTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Portée d'un tableau de bord (ADR 0101, 0141) : un indicateur ne compte un site que si l'utilisateur y détient toutes ses
 * permissions ; il n'entre dans la vue consolidée de l'organisation que s'il les détient sur le tenant entier. Les rapports
 * (gestionnaire, direction) exigent les lectures du pilotage et des coûts, comme l'écran des rapports.
 */
public record PorteeTableau(PorteeUtilisateur portee) {

    private static final Set<String> RAPPORTS = IndicateurPilotage.COUTS_SERVIS.permissions();

    public PorteeTableau {
        Objects.requireNonNull(portee, "portee");
    }

    /** Sites lisibles de chaque indicateur retenu, dans l'ordre de la composition ; un indicateur sans site lisible est retiré. */
    public Map<IndicateurPilotage, List<SitePilotageVue>> lisibles(List<IndicateurPilotage> retenus, List<SitePilotageVue> sites) {
        Map<IndicateurPilotage, List<SitePilotageVue>> lisibles = new LinkedHashMap<>();
        retenus.forEach(indicateur -> {
            List<SitePilotageVue> duSite = sites.stream().filter(site -> autorise(indicateur.permissions(), site)).toList();
            if (!duSite.isEmpty()) {
                lisibles.put(indicateur, duSite);
            }
        });
        return lisibles;
    }

    public AccesTableau acces(boolean litUnIndicateur, List<SitePilotageVue> sites) {
        return new AccesTableau(litUnIndicateur, sites.stream().anyMatch(site -> autorise(RAPPORTS, site)), toutLeTenant(RAPPORTS));
    }

    /** Les permissions de cet indicateur valent-elles sur le tenant entier ? */
    public boolean litToutLeTenant(IndicateurPilotage indicateur) {
        return toutLeTenant(indicateur.permissions());
    }

    private boolean autorise(Set<String> permissions, SitePilotageVue site) {
        return permissions.stream().allMatch(permission -> portee.autorise(permission, site.id().toString()));
    }

    private boolean toutLeTenant(Set<String> permissions) {
        return permissions.stream().allMatch(permission -> portee.installationsAutorisees(permission).isEmpty());
    }
}
