package ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsDateesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsEnVigueur;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Versions en vigueur à la fin d'un jour, publiées par le bottin : l'instant retenu est minuit du lendemain dans le fuseau de
 * l'horloge, celui du jour civil de la plateforme (ADR 0198, qui corrige ADR 0128 : une activation du soir compte pour le jour même).
 */
@Component
public class CompositionsDateesCoutAdaptateur implements CompositionsDateesCout {

    private final CompositionsEnVigueur compositions;
    private final Clock horloge;

    public CompositionsDateesCoutAdaptateur(CompositionsEnVigueur compositions, Clock horloge) {
        this.compositions = compositions;
        this.horloge = horloge;
    }

    @Override
    public List<CompositionVue> enVigueur(LocataireId locataire, Set<UUID> recettes, LocalDate jour) {
        List<UUID> demandees = recettes.stream().sorted().toList();
        List<CompositionVue> lues = new ArrayList<>();
        for (int debut = 0; debut < demandees.size(); debut += CompositionsEnVigueur.RECETTES_MAX) {
            Set<UUID> lot = Set.copyOf(demandees.subList(debut, Math.min(debut + CompositionsEnVigueur.RECETTES_MAX, demandees.size())));
            compositions.aLInstant(locataire, lot, jour.plusDays(1).atStartOfDay(horloge.getZone()).toInstant()).stream()
                    .map(CompositionsCoutAdaptateur::composition).forEach(lues::add);
        }
        return lues;
    }
}
