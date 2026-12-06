package ca.vinaitsolution.vinafoodservice.production.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.CoutPortionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/** Couche anticorruption vers le coût de revient (port publié {@link CoutsPublies}, ADR 0121) : coût par portion d'un mets. */
@Component
public class CoutsProductionAdaptateur implements CoutsProduction {

    private final CoutsPublies couts;

    public CoutsProductionAdaptateur(CoutsPublies couts) {
        this.couts = couts;
    }

    @Override
    public Optional<CoutPortionVue> coutParPortion(LocataireId locataire, SiteId site, LocalDate jour, RecetteId recette) {
        return couts.couts(locataire, new CoutsPublies.Demande(site.valeur(), jour, Set.of(recette.valeur()))).stream()
                .filter(cout -> cout.recetteId().equals(recette.valeur())).findFirst()
                .map(cout -> new CoutPortionVue(cout.coutParPortion(), cout.estPartiel()));
    }
}
