package ca.vinaitsolution.vinafoodservice.menu.infrastructure.prevision.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.FacteurPopulariteVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PopularitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PopulariteVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Couche anticorruption vers la prévision (port publié {@link PopularitesPubliees}, VF-17) : la popularité de chaque repas demandé,
 * rendue dans l'ordre de la demande et rattachée à son repas du cycle.
 */
@Component
public class PopularitesMenuAdaptateur implements PopularitesMenu {

    private final PopularitesPubliees popularites;

    public PopularitesMenuAdaptateur(PopularitesPubliees popularites) {
        this.popularites = popularites;
    }

    @Override
    public List<PopulariteRepasVue> popularites(LocataireId locataire, SiteId site, List<RepasAEstimer> repas) {
        if (repas.isEmpty()) {
            return List.of();
        }
        List<PopulariteVue> lues = popularites.popularites(locataire, new PopularitesPubliees.Demande(site.valeur(), repas.stream()
                .map(demande -> new PopularitesPubliees.Repas(demande.jour(), demande.repas().typeRepas().valeur(),
                        demande.typesPlat().stream().map(TypePlatId::valeur).collect(Collectors.toSet()))).toList()));
        return IntStream.range(0, repas.size()).mapToObj(rang -> vue(repas.get(rang), lues.get(rang))).toList();
    }

    private static PopulariteRepasVue vue(RepasAEstimer demande, PopulariteVue lue) {
        PopulariteVue.Estimation estimation = lue.estimation();
        return new PopulariteRepasVue(demande.repas(), demande.jour(),
                new PopulariteRepasVue.Estimation(estimation.estimee(), estimation.repli(), estimation.observations()),
                estimation.parts().stream().collect(Collectors.toMap(part -> new TypePlatId(part.typePlatId()), PopulariteVue.Part::pourcentage)),
                lue.facteurs().stream().map(facteur -> new FacteurPopulariteVue(facteur.source(), facteur.retenu(), facteur.valeurs()))
                        .toList());
    }
}
