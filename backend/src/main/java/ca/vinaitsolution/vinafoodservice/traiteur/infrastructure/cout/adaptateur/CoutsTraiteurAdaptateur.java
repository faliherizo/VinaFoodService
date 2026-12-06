package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutPortionTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Couche anticorruption vers le coût de revient (port publié {@link CoutsPublies}, ADR 0121) : coût par portion des mets. */
@Component
public class CoutsTraiteurAdaptateur implements CoutsTraiteur {

    private final CoutsPublies couts;

    public CoutsTraiteurAdaptateur(CoutsPublies couts) {
        this.couts = couts;
    }

    @Override
    public Map<UUID, CoutPortionTraiteurVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        return couts.couts(locataire, new CoutsPublies.Demande(site.valeur(), jour, recettes)).stream()
                .collect(Collectors.toUnmodifiableMap(CoutPublieVue::recetteId,
                        cout -> new CoutPortionTraiteurVue(cout.coutParPortion(), cout.estPartiel())));
    }
}
