package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Sites ouverts et leur type, fixés par l'essai (doublure de {@link SitesMenu}, même contrat que l'adaptateur organisation). */
public final class SitesMenuFixes implements SitesMenu {

    private final Set<UUID> ouverts = new HashSet<>();
    private final Map<UUID, TypeSiteId> types = new HashMap<>();
    private int lecturesDeType;

    /** Sites ouverts de n'importe quel tenant, sans type. */
    public static SitesMenuFixes ouverts(UUID... sites) {
        SitesMenuFixes fixes = new SitesMenuFixes();
        fixes.ouverts.addAll(Set.of(sites));
        return fixes;
    }

    /** Déclare ce site ouvert et de ce type. */
    public SitesMenuFixes avecType(UUID site, TypeSiteId type) {
        ouverts.add(site);
        types.put(site, type);
        return this;
    }

    /** Nombre de lectures du type d'un site : l'adaptateur organisation n'est sollicité que si une règle a une portée. */
    public int lecturesDeType() {
        return lecturesDeType;
    }

    @Override
    public boolean estOuvert(LocataireId locataire, SiteId site) {
        return ouverts.contains(site.valeur());
    }

    @Override
    public Optional<TypeSiteId> typeSite(LocataireId locataire, SiteId site) {
        lecturesDeType++;
        return Optional.ofNullable(types.get(site.valeur()));
    }
}
