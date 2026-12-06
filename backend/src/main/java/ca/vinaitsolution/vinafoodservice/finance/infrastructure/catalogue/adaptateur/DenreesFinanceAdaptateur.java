package ca.vinaitsolution.vinafoodservice.finance.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié du catalogue {@link RepertoireDenrees} : nom, état et unité principale. */
@Component
public class DenreesFinanceAdaptateur {

    private final RepertoireDenrees denrees;

    public DenreesFinanceAdaptateur(RepertoireDenrees denrees) {
        this.denrees = denrees;
    }

    public Map<UUID, ObjetFinanceVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        return denrees.denrees(locataire, identifiants).stream().map(DenreesFinanceAdaptateur::objet)
                .collect(Collectors.toUnmodifiableMap(ObjetFinanceVue::id, Function.identity()));
    }

    public List<ObjetFinanceVue> rechercher(LocataireId locataire, String texte) {
        return denrees.rechercher(locataire, texte).stream().map(DenreesFinanceAdaptateur::objet).toList();
    }

    private static ObjetFinanceVue objet(DenreeRepertorieeVue denree) {
        return new ObjetFinanceVue(denree.id(), denree.nom(), denree.estActive(), Optional.of(denree.unitePrincipaleId()));
    }
}
