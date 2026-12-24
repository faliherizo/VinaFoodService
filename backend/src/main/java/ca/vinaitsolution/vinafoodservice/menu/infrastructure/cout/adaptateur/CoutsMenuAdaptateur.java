package ca.vinaitsolution.vinafoodservice.menu.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsVariantesPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutVariantePublieVue;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutVarianteVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le coût de revient (port publié {@link CoutsPublies}, ADR 0121) : coût par portion de chaque mets au
 * site et à la date des prix, son caractère partiel et son intervalle, et celui des mets servis en variante (VF-89) ; rien n'est
 * enregistré.
 */
@Component
public class CoutsMenuAdaptateur implements CoutsMenu {

    private final CoutsPublies couts;
    private final CoutsVariantesPublies variantes;

    public CoutsMenuAdaptateur(CoutsPublies couts, CoutsVariantesPublies variantes) {
        this.couts = couts;
        this.variantes = variantes;
    }

    @Override
    public Map<RecetteId, CoutMetsVue> couts(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes) {
        CoutsPublies.Demande demande = new CoutsPublies.Demande(site.valeur(), jour,
                recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet()));
        return couts.couts(locataire, demande).stream()
                .map(cout -> new CoutMetsVue(cout.recetteId(), cout.coutParPortion(), cout.estPartiel(), cout.intervalle()))
                .collect(Collectors.toMap(vue -> new RecetteId(vue.recetteId()), Function.identity()));
    }

    @Override
    public Map<MetsServi, CoutVarianteVue> variantes(LocataireId locataire, SiteId site, LocalDate jour, Set<MetsServi> servis) {
        if (servis.isEmpty()) {
            return Map.of();
        }
        List<MetsServi> demandes = List.copyOf(servis);
        List<CoutVariantePublieVue> lus = variantes.variantes(locataire, new CoutsVariantesPublies.Demande(site.valeur(), jour,
                demandes.stream().map(servi -> new CoutsVariantesPublies.Variante(servi.recette().valeur(), servi.variante().choix())).toList()));
        Map<MetsServi, CoutVarianteVue> chiffres = new HashMap<>();
        for (int rang = 0; rang < demandes.size(); rang++) {
            CoutVariantePublieVue lu = lus.get(rang);
            chiffres.put(demandes.get(rang), new CoutVarianteVue(CoutVarianteVue.Etat.valueOf(lu.etat()), lu.cout().map(cout ->
                    new CoutMetsVue(cout.recetteId(), cout.coutParPortion(), cout.estPartiel(), cout.intervalle()))));
        }
        return chiffres;
    }
}
