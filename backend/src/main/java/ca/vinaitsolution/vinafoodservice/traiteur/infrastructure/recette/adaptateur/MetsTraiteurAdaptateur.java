package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.MetsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : un mets est une recette ayant une version active. */
@Component
public class MetsTraiteurAdaptateur implements MetsTraiteur {

    private final CompositionsRecettes compositions;

    public MetsTraiteurAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Page<MetsTraiteurVue> actifs(LocataireId locataire, Pagination pagination) {
        return compositions.actives(locataire, Optional.empty(), pagination).convertir(MetsTraiteurAdaptateur::mets);
    }

    @Override
    public Map<UUID, MetsTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes).stream()
                .collect(Collectors.toUnmodifiableMap(CompositionRecetteVue::id, MetsTraiteurAdaptateur::mets));
    }

    private static MetsTraiteurVue mets(CompositionRecetteVue composition) {
        return new MetsTraiteurVue(composition.id(), composition.nom());
    }
}
