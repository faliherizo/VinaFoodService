package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.doublure.DenreesRecetteContrat;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

class DenreesRecetteMemoireTest implements DenreesRecetteContrat {

    private final RecetteDoublures.Denrees memoire = new RecetteDoublures.Denrees();

    @Override
    public DenreesRecette denrees() {
        return memoire;
    }

    @Override
    public UUID connaitre(String code, String nom, boolean estActive, Map<UUID, PresenceAllergene> allergenes) {
        UUID id = UUID.randomUUID();
        memoire.ajouter(new DenreeIngredientVue(id, code, nom, estActive, RecetteDoublures.PROTEINES, RecetteFabrique.KG.valeur(), Map.of(),
                allergenes.entrySet().stream().collect(Collectors.toMap(entree -> new AllergeneId(entree.getKey()), Map.Entry::getValue))));
        return id;
    }

    @Override
    public LocataireId locataire() {
        return RecetteFabrique.locataire();
    }
}
