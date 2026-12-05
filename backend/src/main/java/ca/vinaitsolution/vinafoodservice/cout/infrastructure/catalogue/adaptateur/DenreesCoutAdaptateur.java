package ca.vinaitsolution.vinafoodservice.cout.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Denrées vues du coût : nom, unité principale et conversions publiés par le catalogue (retirées comprises). */
@Component
public class DenreesCoutAdaptateur implements DenreesCout {

    private final RepertoireDenrees repertoire;

    public DenreesCoutAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public Map<DenreeId, DenreeCoutVue> denrees(LocataireId locataire, Set<DenreeId> denrees) {
        return repertoire.denrees(locataire, denrees.stream().map(DenreeId::valeur).collect(Collectors.toSet())).stream()
                .map(denree -> new DenreeCoutVue(denree.id(), denree.nom(),
                        new ConversionsDenree(denree.unitePrincipaleId(), denree.conversions())))
                .collect(Collectors.toMap(denree -> new DenreeId(denree.id()), Function.identity()));
    }
}
