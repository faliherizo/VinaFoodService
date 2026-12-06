package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.FacteurPopulariteVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Doublure de la popularité prévue des repas (VF-17) : les parts fixées pour un type de repas valent pour chaque repas de ce type
 * qui offre tous leurs types de plat ; tout autre repas n'est pas estimé. Elle compte les lectures et garde les repas demandés.
 */
public final class PopularitesMenuFixes implements PopularitesMenu {

    public static final int OBSERVATIONS = 12;

    private final Map<TypeRepasId, Map<TypePlatId, BigDecimal>> parts = new HashMap<>();
    private final List<RepasAEstimer> demandes = new ArrayList<>();
    private int lectures;

    public PopularitesMenuFixes fixer(TypeRepasId typeRepas, Map<TypePlatId, BigDecimal> partsPrevues) {
        parts.put(typeRepas, Map.copyOf(partsPrevues));
        return this;
    }

    @Override
    public List<PopulariteRepasVue> popularites(LocataireId locataire, SiteId site, List<RepasAEstimer> repas) {
        lectures++;
        demandes.addAll(repas);
        return repas.stream().map(PopularitesMenuFixes.this::vue).toList();
    }

    private PopulariteRepasVue vue(RepasAEstimer demande) {
        Map<TypePlatId, BigDecimal> fixees = parts.getOrDefault(demande.repas().typeRepas(), Map.of());
        boolean estimee = !fixees.isEmpty() && demande.typesPlat().equals(fixees.keySet());
        return new PopulariteRepasVue(demande.repas(), demande.jour(), new PopulariteRepasVue.Estimation(estimee, false,
                estimee ? OBSERVATIONS : 0), estimee ? fixees : Map.of(), List.of(new FacteurPopulariteVue("AUTRES_CHOIX", true,
                demande.typesPlat().stream().map(type -> type.valeur().toString()).sorted().collect(Collectors.toList()))));
    }

    public int lectures() {
        return lectures;
    }

    public List<RepasAEstimer> demandes() {
        return List.copyOf(demandes);
    }
}
