package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.norme.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.NormeNutritionnelle;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentPublieVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennes;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Publie aux autres modules le tableau de la valeur nutritive et la norme des valeurs quotidiennes retenue par la configuration
 * (VF-05b, ADR 0118) : les codes traversent la frontière en texte pour que les recettes n'importent pas le domaine du catalogue.
 */
@Component
public class NormeNutritionnelleAdaptateur implements NormeNutritionnelle {

    private static final List<NutrimentPublieVue> TABLEAU = Arrays.stream(Nutriment.values())
            .map(nutriment -> new NutrimentPublieVue(nutriment.name(), nutriment.unite().name())).toList();

    private final PolitiqueValeursQuotidiennes politique;

    public NormeNutritionnelleAdaptateur(PolitiqueValeursQuotidiennes politique) {
        this.politique = politique;
    }

    @Override
    public String reference() {
        return politique.reference();
    }

    @Override
    public List<NutrimentPublieVue> nutriments() {
        return TABLEAU;
    }

    @Override
    public Map<String, Integer> pourcentages(Map<String, BigDecimal> quantites) {
        Map<Nutriment, BigDecimal> connus = new EnumMap<>(Nutriment.class);
        quantites.forEach((code, quantite) -> nutriment(code).ifPresent(nutriment -> connus.put(nutriment, quantite)));
        Map<String, Integer> pourcentages = new LinkedHashMap<>();
        politique.pourcentages(connus).forEach((nutriment, pourcentage) -> pourcentages.put(nutriment.name(), pourcentage));
        return Map.copyOf(pourcentages);
    }

    private static Optional<Nutriment> nutriment(String code) {
        return Arrays.stream(Nutriment.values()).filter(nutriment -> nutriment.name().equals(code)).findFirst();
    }
}
