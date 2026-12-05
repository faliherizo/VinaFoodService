package ca.vinaitsolution.vinafoodservice.menu.infrastructure.recette.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Couche anticorruption vers le bottin (port publié {@link CompositionsRecettes}) : un mets est une recette ayant une version
 * active ; seuls son nom et son type de plat sont lus. La variante servie d'un gabarit n'est pas publiée (point ouvert de VF-08).
 */
@Component
public class MetsMenuAdaptateur implements MetsMenu {

    private final CompositionsRecettes compositions;

    public MetsMenuAdaptateur(CompositionsRecettes compositions) {
        this.compositions = compositions;
    }

    @Override
    public Page<MetsVue> mets(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
        return compositions.actives(locataire, typePlat.map(TypePlatId::valeur), pagination)
                .convertir(composition -> new MetsVue(composition.id(), composition.nom(), composition.typePlatId()));
    }
}
