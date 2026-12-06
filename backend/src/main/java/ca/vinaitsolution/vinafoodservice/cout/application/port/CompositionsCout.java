package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Recettes actives à chiffrer, triées par nom (couche anticorruption vers le bottin). */
public interface CompositionsCout {

    Page<CompositionVue> actives(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination);

    /**
     * Compositions actives de ces recettes (VF-08 ; au plus les 500 recettes d'une demande de coût), lues par leurs identifiants et
     * triées par nom puis identifiant ; une recette inconnue, d'un autre tenant ou sans version active n'est pas rendue.
     */
    List<CompositionVue> desRecettes(LocataireId locataire, Set<UUID> recettes);
}
