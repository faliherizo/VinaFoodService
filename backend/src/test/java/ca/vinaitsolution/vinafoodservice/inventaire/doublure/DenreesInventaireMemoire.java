package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Denrées du catalogue en mémoire, retirées comprises, communes à tous les tenants de l'essai. */
public class DenreesInventaireMemoire implements DenreesInventaire {

    private final List<DenreeInventaireVue> denrees;

    public DenreesInventaireMemoire(DenreeInventaireVue... denrees) {
        this.denrees = List.of(denrees);
    }

    @Override
    public Map<DenreeId, DenreeInventaireVue> denrees(LocataireId locataire, Set<DenreeId> demandees) {
        return denrees.stream().filter(denree -> demandees.contains(new DenreeId(denree.id())))
                .collect(Collectors.toMap(denree -> new DenreeId(denree.id()), Function.identity()));
    }

    @Override
    public Map<String, DenreeInventaireVue> parCodes(LocataireId locataire, Set<String> codes) {
        Set<String> majuscules = codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        return denrees.stream().filter(denree -> majuscules.contains(denree.code().toUpperCase(Locale.ROOT)))
                .collect(Collectors.toMap(denree -> denree.code().toUpperCase(Locale.ROOT), Function.identity()));
    }
}
