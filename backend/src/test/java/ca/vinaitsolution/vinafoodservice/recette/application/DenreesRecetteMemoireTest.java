package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import ca.vinaitsolution.vinafoodservice.recette.doublure.DenreesRecetteContrat;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

class DenreesRecetteMemoireTest implements DenreesRecetteContrat {

    private static final UUID GRAMME = UUID.fromString("00000000-0000-4000-8000-00000000a009");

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
    public UUID connaitreNourrie(boolean parPortion) {
        UUID id = UUID.randomUUID();
        memoire.ajouter(new DenreeIngredientVue(id, "PRO-0001", "Poulet", true, RecetteDoublures.PROTEINES, RecetteFabrique.KG.valeur(),
                Map.of(gramme(), new BigDecimal("0.001")), Map.of()));
        Map<String, BigDecimal> energie = Map.of("ENERGIE", new BigDecimal("120"));
        memoire.nourrir(id, parPortion ? ValeursDenree.parPortion(new Quantite(new BigDecimal("250"), new UniteId(gramme())), energie)
                : ValeursDenree.pourCentGrammes(energie));
        return id;
    }

    @Override
    public UUID gramme() {
        return GRAMME;
    }

    @Override
    public LocataireId locataire() {
        return RecetteFabrique.locataire();
    }
}
