package ca.vinaitsolution.vinafoodservice.finance.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Couche anticorruption vers le coût de revient (port publié {@link CoutsPublies}, ADR 0121) : coût par portion des mets. */
@Component
public class CoutsTransfertAdaptateur implements CoutsTransfert {

    private final CoutsPublies couts;

    public CoutsTransfertAdaptateur(CoutsPublies couts) {
        this.couts = couts;
    }

    @Override
    public Map<UUID, CoutMetsVue> coutsParPortion(LocataireId locataire, SiteId site, LocalDate jour, Set<UUID> recettes) {
        return couts.couts(locataire, new CoutsPublies.Demande(site.valeur(), jour, recettes)).stream()
                .map(cout -> new CoutMetsVue(cout.recetteId(), cout.coutParPortion(), cout.estPartiel()))
                .collect(Collectors.toUnmodifiableMap(CoutMetsVue::recetteId, Function.identity()));
    }
}
