package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DenreesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié du catalogue {@link RepertoireDenrees} : nom, état et unité principale. */
@Component
public class DenreesTraiteurAdaptateur implements DenreesTraiteur {

    private final RepertoireDenrees denrees;

    public DenreesTraiteurAdaptateur(RepertoireDenrees denrees) {
        this.denrees = denrees;
    }

    @Override
    @ReferentielBorne
    public List<DenreeTraiteurVue> rechercher(LocataireId locataire, String texte) {
        return denrees.rechercher(locataire, texte).stream().map(DenreesTraiteurAdaptateur::denree).toList();
    }

    @Override
    public Map<UUID, DenreeTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> identifiants) {
        if (identifiants.isEmpty()) {
            return Map.of();
        }
        return denrees.denrees(locataire, identifiants).stream()
                .collect(Collectors.toUnmodifiableMap(DenreeRepertorieeVue::id, DenreesTraiteurAdaptateur::denree));
    }

    private static DenreeTraiteurVue denree(DenreeRepertorieeVue vue) {
        return new DenreeTraiteurVue(vue.id(), vue.nom(), vue.estActive(), vue.unitePrincipaleId());
    }
}
