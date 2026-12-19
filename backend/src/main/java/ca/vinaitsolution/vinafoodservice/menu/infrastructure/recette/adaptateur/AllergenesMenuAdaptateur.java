package ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.AllergenesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.AllergeneMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.AllergenesPublies;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié des allergènes du bottin (VF-42) : aucun de ses types ne traverse la frontière. */
@Component
public class AllergenesMenuAdaptateur implements AllergenesMenu {

    private final AllergenesPublies allergenes;

    public AllergenesMenuAdaptateur(AllergenesPublies allergenes) {
        this.allergenes = allergenes;
    }

    @Override
    public Map<RecetteId, List<AllergeneMenuVue>> allergenes(LocataireId locataire, Set<RecetteId> recettes) {
        Map<RecetteId, List<AllergeneMenuVue>> lus = new HashMap<>();
        allergenes.desRecettes(locataire, recettes.stream().map(RecetteId::valeur).collect(Collectors.toSet()))
                .forEach((recette, publies) -> lus.put(new RecetteId(recette), publies.stream()
                        .map(publie -> new AllergeneMenuVue(publie.allergeneId(), publie.libelles(), publie.presence())).toList()));
        return lus;
    }
}
