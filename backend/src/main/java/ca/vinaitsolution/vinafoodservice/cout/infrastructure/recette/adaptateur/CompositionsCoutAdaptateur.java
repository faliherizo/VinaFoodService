package ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteDemandeeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Recettes vues du coût : la composition prévue de leur version active, la composition effective d'une variante (VF-88) et celle des
 * variantes servies par un menu (VF-89), publiées par le bottin.
 */
@Component
public class CompositionsCoutAdaptateur implements CompositionsCout {

    private final CompositionsRecettes compositions;
    private final VariantesRecettes variantes;
    private final VariantesServies servies;

    public CompositionsCoutAdaptateur(CompositionsRecettes compositions, VariantesRecettes variantes, VariantesServies servies) {
        this.compositions = compositions;
        this.variantes = variantes;
        this.servies = servies;
    }

    @Override
    public Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        return compositions.actives(locataire, typePlat.map(TypePlatId::valeur), pagination)
                .convertir(CompositionsCoutAdaptateur::composition);
    }

    @Override
    public List<CompositionVue> desRecettes(LocataireId locataire, Set<UUID> recettes) {
        if (recettes.isEmpty()) {
            return List.of();
        }
        return compositions.desRecettes(locataire, recettes).stream().map(CompositionsCoutAdaptateur::composition).toList();
    }

    @Override
    public Optional<CompositionVue> variante(LocataireId locataire, Variante variante) {
        return variantes.variante(locataire, new VariantesRecettes.Demande(variante.recette(), variante.numero(), variante.choix()))
                .map(CompositionsCoutAdaptateur::composition);
    }

    @Override
    public List<VarianteServieLueVue> variantesServies(LocataireId locataire, List<VarianteDemandeeVue> demandes) {
        if (demandes.isEmpty()) {
            return List.of();
        }
        List<VarianteServieVue> lues = servies.variantes(locataire, demandes.stream()
                .map(demande -> new DemandeVarianteVue(demande.recette(), demande.choix())).toList());
        return IntStream.range(0, demandes.size()).mapToObj(rang -> new VarianteServieLueVue(demandes.get(rang),
                VarianteServieLueVue.Etat.valueOf(lues.get(rang).etat().name()),
                lues.get(rang).composition().map(CompositionsCoutAdaptateur::composition))).toList();
    }

    static CompositionVue composition(CompositionRecetteVue recette) {
        return new CompositionVue(recette.id(), recette.nom(), recette.typePlatId(), recette.version(), recette.portionsBase(),
                recette.lignes().stream().map(ligne -> new CompositionVue.Ingredient(ligne.rang(), ligne.denreeId(), ligne.quantite(),
                        ligne.uniteId())).toList());
    }
}
