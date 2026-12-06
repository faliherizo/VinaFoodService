package ca.vinaitsolution.vinafoodservice.production.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : un mets est une recette ayant une version active. */
@Component
public class MetsProductionAdaptateur implements MetsProduction {

    private final CompositionsRecettes compositions;

    public MetsProductionAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Page<MetsProductionVue> actifs(LocataireId locataire, Pagination pagination) {
        return compositions.actives(locataire, Optional.empty(), pagination).convertir(MetsProductionAdaptateur::mets);
    }

    @Override
    public Map<RecetteId, MetsProductionVue> parIdentifiants(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toUnmodifiableMap(composition -> new RecetteId(composition.id()), MetsProductionAdaptateur::mets));
    }

    private static MetsProductionVue mets(CompositionRecetteVue composition) {
        return new MetsProductionVue(composition.id(), composition.nom());
    }
}
