package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Denrées vues de l'approvisionnement : nom, unité principale et conversions publiés par le catalogue (retirées comprises). */
@Component
public class DenreesApprovisionnementAdaptateur implements DenreesApprovisionnement {

    private final RepertoireDenrees repertoire;

    public DenreesApprovisionnementAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public Map<DenreeId, ConversionsDenree> denrees(LocataireId locataire, Set<DenreeId> denrees) {
        if (denrees.isEmpty()) {
            return Map.of();
        }
        return repertoire.denrees(locataire, denrees.stream().map(DenreeId::valeur).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(denree -> new DenreeId(denree.id()), DenreesApprovisionnementAdaptateur::conversions));
    }

    private static ConversionsDenree conversions(DenreeRepertorieeVue denree) {
        return new ConversionsDenree(denree.nom(), new UniteId(denree.unitePrincipaleId()), denree.conversions().entrySet().stream()
                .collect(Collectors.toMap(conversion -> new UniteId(conversion.getKey()), Map.Entry::getValue)));
    }
}
