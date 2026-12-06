package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.CompositionsEnVigueur;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Compositions des versions en vigueur à un instant (VF-24) : activée strictement avant l'instant, remplacée à l'instant ou après
 * (ou jamais). Deux requêtes JPQL au texte fixe et paramétrées, bornées par la demande (≤ 500 recettes) ; ingrédients chargés par
 * lots.
 */
@Component
public class CompositionsEnVigueurAdaptateur implements CompositionsEnVigueur {

    private static final String VERSIONS = "select v from VersionRecetteJpa v where v.locataireId = :locataire and v.recetteId in :ids"
            + " and v.activeeLe is not null and v.activeeLe < :instant and (v.remplaceeLe is null or v.remplaceeLe >= :instant)";
    private static final String RECETTES = "select r from RecetteJpa r where r.locataireId = :locataire and r.id in :ids";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CompositionsEnVigueurAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompositionRecetteVue> aLInstant(LocataireId locataire, Set<UUID> recettes, Instant instant) {
        if (recettes.isEmpty()) {
            return List.of();
        }
        if (recettes.size() > RECETTES_MAX) {
            throw new IllegalArgumentException("Au plus " + RECETTES_MAX + " recettes par lecture");
        }
        portee.appliquer(locataire);
        Map<UUID, VersionRecetteJpa> versions = entites.createQuery(VERSIONS, VersionRecetteJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("ids", recettes).setParameter("instant", instant)
                .getResultList().stream().collect(Collectors.toMap(version -> version.cle().recetteId(), Function.identity()));
        if (versions.isEmpty()) {
            return List.of();
        }
        return entites.createQuery(RECETTES, RecetteJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("ids", versions.keySet()).getResultList().stream()
                .sorted(Comparator.comparing((RecetteJpa recette) -> recette.fiche().nomNormalise()).thenComparing(recette -> recette.cle().id()))
                .map(recette -> CompositionsRecettesAdaptateur.composition(recette, versions.get(recette.cle().id()))).toList();
    }
}
