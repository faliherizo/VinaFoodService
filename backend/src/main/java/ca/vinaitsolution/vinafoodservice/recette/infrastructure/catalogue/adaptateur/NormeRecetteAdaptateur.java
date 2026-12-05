package ca.vinaitsolution.vinafoodservice.recette.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.NormeNutritionnelle;
import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentNormeVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Couche anticorruption vers le port publié {@link NormeNutritionnelle} du catalogue (VF-05b). */
@Component
public class NormeRecetteAdaptateur implements NormeRecette {

    private final NormeNutritionnelle norme;

    public NormeRecetteAdaptateur(NormeNutritionnelle norme) {
        this.norme = norme;
    }

    @Override
    public String reference() {
        return norme.reference();
    }

    @Override
    public List<NutrimentNormeVue> nutriments() {
        return norme.nutriments().stream().map(nutriment -> new NutrimentNormeVue(nutriment.code(), nutriment.unite())).toList();
    }

    @Override
    public Map<String, Integer> pourcentages(Map<String, BigDecimal> quantites) {
        return norme.pourcentages(quantites);
    }
}
