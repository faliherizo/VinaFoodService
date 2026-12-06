package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CompositionsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CompositionProduiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/** Composition prévue de la version active d'une recette, publiée par le bottin (VF-06, port {@code CompositionsRecettes}). */
@Component
public class CompositionsInventaireAdaptateur implements CompositionsInventaire {

    private final CompositionsRecettes compositions;

    public CompositionsInventaireAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Optional<CompositionProduiteVue> composition(LocataireId locataire, RecetteId recette) {
        return compositions.desRecettes(locataire, Set.of(recette.valeur())).stream().findFirst()
                .map(lue -> new CompositionProduiteVue(lue.portionsBase(), lue.lignes().stream()
                        .map(ligne -> new CompositionProduiteVue.Ingredient(new DenreeId(ligne.denreeId()), ligne.quantite(),
                                new UniteId(ligne.uniteId()))).toList()));
    }
}
