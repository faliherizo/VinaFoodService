package ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsDateesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsEnVigueur;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Versions en vigueur à la fin d'un jour, publiées par le bottin : l'instant retenu est minuit UTC du lendemain, fuseau de la base
 * des horodatages d'activation (une activation du soir, heure de l'Est, compte pour le lendemain : écart accepté, ADR 0128).
 */
@Component
public class CompositionsDateesCoutAdaptateur implements CompositionsDateesCout {

    private final CompositionsEnVigueur compositions;

    public CompositionsDateesCoutAdaptateur(CompositionsEnVigueur compositions) {
        this.compositions = compositions;
    }

    @Override
    public List<CompositionVue> enVigueur(LocataireId locataire, Set<UUID> recettes, LocalDate jour) {
        List<UUID> demandees = recettes.stream().sorted().toList();
        List<CompositionVue> lues = new ArrayList<>();
        for (int debut = 0; debut < demandees.size(); debut += CompositionsEnVigueur.RECETTES_MAX) {
            Set<UUID> lot = Set.copyOf(demandees.subList(debut, Math.min(debut + CompositionsEnVigueur.RECETTES_MAX, demandees.size())));
            compositions.aLInstant(locataire, lot, jour.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)).stream()
                    .map(CompositionsCoutAdaptateur::composition).forEach(lues::add);
        }
        return lues;
    }
}
