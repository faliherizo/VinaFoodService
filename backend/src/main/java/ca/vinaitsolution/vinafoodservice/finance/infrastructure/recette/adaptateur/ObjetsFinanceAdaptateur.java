package ca.vinaitsolution.vinafoodservice.finance.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.catalogue.adaptateur.DenreesFinanceAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers les recettes ({@link CompositionsRecettes} : un mets est actif s'il a une version active) et, par
 * {@link DenreesFinanceAdaptateur}, vers le catalogue des denrées.
 */
@Component
public class ObjetsFinanceAdaptateur implements ObjetsFinance {

    private final CompositionsRecettes compositions;
    private final DenreesFinanceAdaptateur denrees;

    public ObjetsFinanceAdaptateur(CompositionsRecettes compositions, DenreesFinanceAdaptateur denrees) {
        this.compositions = compositions;
        this.denrees = denrees;
    }

    @Override
    public Map<UUID, ObjetFinanceVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        return denrees.denrees(locataire, identifiants);
    }

    @Override
    public Map<UUID, ObjetFinanceVue> mets(LocataireId locataire, Set<UUID> recettes) {
        return compositions.desRecettes(locataire, recettes).stream().map(ObjetsFinanceAdaptateur::mets)
                .collect(Collectors.toUnmodifiableMap(ObjetFinanceVue::id, Function.identity()));
    }

    @Override
    @ReferentielBorne
    public List<ObjetFinanceVue> rechercherDenrees(LocataireId locataire, String texte) {
        return denrees.rechercher(locataire, texte);
    }

    @Override
    public Page<ObjetFinanceVue> metsActifs(LocataireId locataire, Pagination pagination) {
        return compositions.actives(locataire, Optional.empty(), pagination).convertir(ObjetsFinanceAdaptateur::mets);
    }

    private static ObjetFinanceVue mets(CompositionRecetteVue composition) {
        return new ObjetFinanceVue(composition.id(), composition.nom(), true, Optional.empty());
    }
}
