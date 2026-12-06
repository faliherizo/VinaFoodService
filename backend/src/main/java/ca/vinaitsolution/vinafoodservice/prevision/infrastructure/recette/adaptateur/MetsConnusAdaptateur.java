package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}, VF-18) : nom et type de la version active. */
@Component
public class MetsConnusAdaptateur implements MetsConnus {

    private final CompositionsRecettes compositions;

    public MetsConnusAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Map<RecetteId, MetsConnuVue> mets(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toUnmodifiableMap(composition -> new RecetteId(composition.id()),
                        composition -> new MetsConnuVue(composition.nom(), new TypePlatId(composition.typePlatId()))));
    }
}
