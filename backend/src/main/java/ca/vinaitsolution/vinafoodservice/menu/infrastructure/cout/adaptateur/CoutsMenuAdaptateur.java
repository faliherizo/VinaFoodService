package ca.vinaitsolution.vinafoodservice.menu.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le coût de revient (port publié {@link CoutsPublies}, ADR 0121) : coût par portion de chaque mets au
 * site et à la date des prix, son caractère partiel et son intervalle ; rien n'est enregistré.
 */
@Component
public class CoutsMenuAdaptateur implements CoutsMenu {

    private final CoutsPublies couts;

    public CoutsMenuAdaptateur(CoutsPublies couts) {
        this.couts = couts;
    }

    @Override
    public Map<RecetteId, CoutMetsVue> couts(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes) {
        CoutsPublies.Demande demande = new CoutsPublies.Demande(site.valeur(), jour,
                recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet()));
        return couts.couts(locataire, demande).stream()
                .map(cout -> new CoutMetsVue(cout.recetteId(), cout.coutParPortion(), cout.estPartiel(), cout.intervalle()))
                .collect(Collectors.toMap(vue -> new RecetteId(vue.recetteId()), Function.identity()));
    }
}
