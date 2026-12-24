package ca.vinaitsolution.vinafoodservice.recette.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Variante publiée (VF-88) : la version lue par le port du bottin, puis le contenu effectif calculé par le domaine
 * ({@link ContenuVersion#substituer}), comme pour la fiche et la valeur nutritive ; deux lectures (la fiche pour le nom et le type de
 * plat, la version pour son contenu). La portée du bottin s'applique ici, avant toute lecture ou validation des choix : la variante
 * expose la composition d'une version quelconque, brouillon compris (API3), et tout consommateur du port en hérite.
 */
@Component
public class VariantesRecettesAdaptateur implements VariantesRecettes {

    private final RecetteLecture lecture;
    private final PorteeRecette portee;

    public VariantesRecettesAdaptateur(RecetteLecture lecture, PorteeRecette portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    @Override
    public Optional<CompositionRecetteVue> variante(LocataireId locataire, Demande demande) {
        if (!portee.estOuverte(PermissionRecette.LIRE)) {
            return Optional.empty();
        }
        Substitutions substitutions = substitutions(demande.choix());
        RecetteId identifiant = new RecetteId(demande.recette());
        return lecture.recette(locataire, identifiant).flatMap(fiche -> lecture.version(locataire, identifiant, demande.numero())
                .map(lue -> composition(fiche, demande.numero(), lue.contenu().substituer(substitutions))));
    }

    private static Substitutions substitutions(Map<Integer, UUID> choix) {
        Map<Integer, DenreeId> parRang = new HashMap<>();
        choix.forEach((rang, denree) -> parRang.put(rang, new DenreeId(denree)));
        return new Substitutions(parRang);
    }

    private static CompositionRecetteVue composition(RecetteVue fiche, int numero, ContenuVersion effectif) {
        List<Ingredient> ingredients = effectif.ingredients();
        List<LigneCompositionVue> lignes = IntStream.range(0, ingredients.size()).mapToObj(indice -> new LigneCompositionVue(indice + 1,
                ingredients.get(indice).denree().valeur(), ingredients.get(indice).quantite().valeur(),
                ingredients.get(indice).quantite().unite().valeur())).toList();
        return new CompositionRecetteVue(fiche.identification().id(), fiche.identification().nom(), fiche.identification().typePlatId(),
                numero, effectif.portionnement().portionsBase().valeur(), lignes);
    }
}
