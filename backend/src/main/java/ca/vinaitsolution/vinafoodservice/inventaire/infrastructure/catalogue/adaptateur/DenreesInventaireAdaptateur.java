package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Denrées vues de l'inventaire : code, nom, état, unité principale et conversions publiés par le catalogue (retirées comprises). */
@Component
public class DenreesInventaireAdaptateur implements DenreesInventaire {

    private final RepertoireDenrees repertoire;

    public DenreesInventaireAdaptateur(RepertoireDenrees repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public Map<DenreeId, DenreeInventaireVue> denrees(LocataireId locataire, Set<DenreeId> denrees) {
        if (denrees.isEmpty()) {
            return Map.of();
        }
        return repertoire.denrees(locataire, denrees.stream().map(DenreeId::valeur).collect(Collectors.toSet())).stream()
                .map(denree -> new DenreeInventaireVue(denree.id(), denree.code(), denree.nom(), denree.estActive(),
                        new ConversionsDenree(new UniteId(denree.unitePrincipaleId()), denree.conversions())))
                .collect(Collectors.toMap(denree -> new DenreeId(denree.id()), Function.identity()));
    }
}
