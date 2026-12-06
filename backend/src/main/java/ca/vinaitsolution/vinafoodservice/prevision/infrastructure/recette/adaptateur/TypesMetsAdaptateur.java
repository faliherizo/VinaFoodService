package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : seul le type de plat de la version active est lu
 * (toujours renseigné : contrainte {@code NOT NULL} de {@code recette.recette}).
 * La composition entière est rendue par ce port ; un port léger des types suffira si la mesure le demande (point ouvert de VF-17).
 */
@Component
public class TypesMetsAdaptateur implements TypesMets {

    private final CompositionsRecettes compositions;

    public TypesMetsAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Map<RecetteId, TypePlatId> types(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return Map.of();
        }
        return compositions.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toUnmodifiableMap(composition -> new RecetteId(composition.id()),
                        composition -> new TypePlatId(composition.typePlatId())));
    }
}
