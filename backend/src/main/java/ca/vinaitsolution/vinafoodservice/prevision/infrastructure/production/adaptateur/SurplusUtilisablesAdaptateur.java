package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusParMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusUtilisableVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

/** Couche anticorruption vers la production (port publié {@link SurplusParMetsPublies}, VF-18) : rien n'est enregistré. */
@Component
public class SurplusUtilisablesAdaptateur implements SurplusUtilisables {

    private final SurplusParMetsPublies surplus;

    public SurplusUtilisablesAdaptateur(SurplusParMetsPublies surplus) {
        this.surplus = surplus;
    }

    @Override
    public Map<RecetteId, BigDecimal> portions(LocataireId locataire, Demande demande) {
        if (demande.recettes().isEmpty()) {
            return Map.of();
        }
        return surplus.utilisables(locataire, new SurplusParMetsPublies.Demande(demande.site().valeur(), demande.jour(),
                demande.repas().valeur(), demande.recettes().stream().map(RecetteId::valeur).collect(Collectors.toSet()))).stream()
                .collect(Collectors.toUnmodifiableMap(ligne -> new RecetteId(ligne.recetteId()), SurplusUtilisableVue::portions));
    }
}
