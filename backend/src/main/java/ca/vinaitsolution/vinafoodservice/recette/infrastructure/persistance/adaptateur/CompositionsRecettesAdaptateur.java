package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.VersionRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.IngredientJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Compositions prévues des versions actives (VF-06) : la page des recettes qui ont une version active, filtrée et triée en base par
 * une requête JPQL au texte fixe et paramétrée, puis leurs seules versions actives en une lecture (ingrédients chargés par lots).
 */
@Component
public class CompositionsRecettesAdaptateur implements CompositionsRecettes {

    private static final UUID AUCUN = new UUID(0, 0);
    private static final String ACTIVE = EtatVersion.ACTIVE.name();
    private static final String FILTRES = " from RecetteJpa r where r.locataireId = :locataire"
            + " and (:tousTypes = true or r.typePlatId = :typePlat)"
            + " and exists (select 1 from VersionRecetteJpa a where a.locataireId = r.locataireId and a.recetteId = r.id"
            + " and a.etat = :active)";
    private static final String PAGE = "select r" + FILTRES + " order by r.nomNormalise, r.id";
    private static final String TOTAL = "select count(r)" + FILTRES;

    private final VersionRecetteDepot versions;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CompositionsRecettesAdaptateur(RecetteRepositoryAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.versions = depots.versions();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompositionRecetteVue> actives(LocataireId locataire, Optional<UUID> typePlat, Pagination pagination) {
        portee.appliquer(locataire);
        List<RecetteJpa> recettes = parametrer(entites.createQuery(PAGE, RecetteJpa.class), locataire, typePlat)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = parametrer(entites.createQuery(TOTAL, Long.class), locataire, typePlat).getSingleResult();
        Map<UUID, VersionRecetteJpa> actives = recettes.isEmpty() ? Map.of()
                : versions.findByLocataireIdAndRecetteIdInAndEtat(locataire.valeur(),
                        recettes.stream().map(recette -> recette.cle().id()).toList(), ACTIVE).stream()
                .collect(Collectors.toMap(version -> version.cle().recetteId(), Function.identity()));
        // Une activation concurrente peut remplacer la version active entre les deux lectures (READ COMMITTED) : la recette est
        // alors omise de cette page plutôt que lue sans version (elle revient à la lecture suivante).
        return new Page<>(recettes.stream().filter(recette -> actives.containsKey(recette.cle().id()))
                .map(recette -> composition(recette, actives.get(recette.cle().id()))).toList(),
                pagination.page(), pagination.taille(), total);
    }

    static CompositionRecetteVue composition(RecetteJpa recette, VersionRecetteJpa active) {
        List<IngredientJpa> ingredients = active.lignes().ingredients();
        List<LigneCompositionVue> lignes = IntStream.range(0, ingredients.size()).mapToObj(indice -> new LigneCompositionVue(
                indice + 1, ingredients.get(indice).denreeId(), ingredients.get(indice).quantite(), ingredients.get(indice).uniteId()))
                .toList();
        return new CompositionRecetteVue(recette.cle().id(), recette.fiche().nom(), recette.fiche().typePlatId(), active.cle().numero(),
                active.contenu().portionnement().portionsBase(), lignes);
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, Optional<UUID> typePlat) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("tousTypes", typePlat.isEmpty())
                .setParameter("typePlat", typePlat.orElse(AUCUN)).setParameter("active", ACTIVE);
    }
}
