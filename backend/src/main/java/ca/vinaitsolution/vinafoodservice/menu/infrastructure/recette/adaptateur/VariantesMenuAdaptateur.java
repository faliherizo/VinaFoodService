package ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié des variantes servies du bottin (VF-89). */
@Component
public class VariantesMenuAdaptateur implements VariantesMenu {

    private final VariantesServies variantes;

    public VariantesMenuAdaptateur(VariantesServies variantes) {
        this.variantes = variantes;
    }

    @Override
    public Map<RecetteId, GabaritMetsVue> gabarits(LocataireId locataire, Set<RecetteId> mets) {
        if (mets.isEmpty()) {
            return Map.of();
        }
        return variantes.gabarits(locataire, mets.stream().map(RecetteId::valeur).collect(Collectors.toSet())).values().stream()
                .collect(Collectors.toUnmodifiableMap(gabarit -> new RecetteId(gabarit.recetteId()), VariantesMenuAdaptateur::gabarit));
    }

    @Override
    public Set<RecetteId> nonPrevues(LocataireId locataire, Map<RecetteId, VarianteServie> choisies) {
        if (choisies.isEmpty()) {
            return Set.of();
        }
        List<DemandeVarianteVue> demandes = choisies.entrySet().stream()
                .map(choisie -> new DemandeVarianteVue(choisie.getKey().valeur(), choisie.getValue().choix())).toList();
        return variantes.variantes(locataire, demandes).stream().filter(lue -> lue.etat() != VarianteServieVue.Etat.APPLICABLE)
                .map(lue -> new RecetteId(lue.demande().recette())).collect(Collectors.toUnmodifiableSet());
    }

    private static GabaritMetsVue gabarit(GabaritActifVue lu) {
        return new GabaritMetsVue(lu.recetteId(), lu.version(), lu.composantes().stream().map(composante -> new GabaritMetsVue.Composante(
                composante.rang(), denree(composante.prevue()), composante.substituts().stream().map(VariantesMenuAdaptateur::denree).toList()))
                .toList());
    }

    private static GabaritMetsVue.Denree denree(GabaritActifVue.Denree lue) {
        return new GabaritMetsVue.Denree(lue.id(), lue.nom());
    }
}
