package ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.LireDenreeRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennes;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Fiche d'une denrée et sa version courante (EF-29, EF-30) ; vide si elle est inconnue ou d'un autre tenant. Chaque nutriment porte
 * le pourcentage de la valeur quotidienne de la norme que la configuration a choisie, et la norme est nommée (ADR 0104).
 */
public class LireDenreeGestionnaire {

    private final DenreeLecture lecture;
    private final PorteeCatalogue portee;
    private final PolitiqueValeursQuotidiennes valeursQuotidiennes;

    public LireDenreeGestionnaire(DenreeLecture lecture, PorteeCatalogue portee, PolitiqueValeursQuotidiennes valeursQuotidiennes) {
        this.lecture = lecture;
        this.portee = portee;
        this.valeursQuotidiennes = valeursQuotidiennes;
    }

    /** @throws CatalogueHorsPortee si la permission de lire ne vaut sur aucun site */
    public Optional<DenreeDetailVue> traiter(LireDenreeRequete requete) {
        if (!portee.estOuverte(PermissionCatalogue.LIRE)) {
            throw new CatalogueHorsPortee();
        }
        return lecture.denree(requete.locataire(), requete.denree())
                .map(detail -> detail.valeursNutritives().map(valeurs -> detail.avecValeurs(enrichies(valeurs))).orElse(detail));
    }

    private ValeursNutritivesVue enrichies(ValeursNutritivesVue valeurs) {
        Map<Nutriment, BigDecimal> quantites = new EnumMap<>(Nutriment.class);
        valeurs.nutriments().forEach(nutriment -> quantites.put(Nutriment.valueOf(nutriment.nutriment()), nutriment.quantite()));
        Map<Nutriment, Integer> pourcentages = valeursQuotidiennes.pourcentages(quantites);
        return valeurs.enrichies(valeursQuotidiennes.reference(), valeurs.nutriments().stream()
                .map(nutriment -> new NutrimentVue(nutriment.nutriment(), nutriment.quantite(), nutriment.unite(),
                        Optional.ofNullable(pourcentages.get(Nutriment.valueOf(nutriment.nutriment()))))).toList());
    }
}
