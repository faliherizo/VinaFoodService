package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Denrées du catalogue (nom, unité principale), lues par son port publié, retirées comprises. */
@Component
public class DenreesPilotageAdaptateur implements DenreesPilotage {

    private final RepertoireDenrees repertoire;

    public DenreesPilotageAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, DenreePilotageVue> denrees(LocataireId locataire, Set<UUID> denrees) {
        if (denrees.isEmpty()) {
            return Map.of();
        }
        return repertoire.denrees(locataire, denrees).stream().collect(Collectors.toMap(DenreeRepertorieeVue::id,
                denree -> new DenreePilotageVue(denree.id(), denree.nom(), denree.unitePrincipaleId())));
    }

    @Override
    @ReferentielBorne
    public List<DenreePilotageVue> rechercher(LocataireId locataire, String texte) {
        return repertoire.rechercher(locataire, texte).stream()
                .map(denree -> new DenreePilotageVue(denree.id(), denree.nom(), denree.unitePrincipaleId())).toList();
    }
}
