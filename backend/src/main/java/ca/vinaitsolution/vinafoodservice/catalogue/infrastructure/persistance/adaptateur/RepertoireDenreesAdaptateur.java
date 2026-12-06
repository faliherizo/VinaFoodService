package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutritionRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.AllergeneDenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ConversionUniteJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.NutrimentDenreeJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Denrées publiées aux recettes, en requêtes JPQL paramétrées ; les allergènes et conversions se chargent par lots
 * ({@code @BatchSize} de {@link DenreeJpa}). La recherche ignore la casse et échappe les caractères spéciaux de {@code LIKE}.
 */
@Component
public class RepertoireDenreesAdaptateur implements RepertoireDenrees {

    private static final String PAR_IDENTIFIANTS = "select d from DenreeJpa d where d.locataireId = :locataire and d.id in :ids";
    private static final String PAR_CODES = "select d from DenreeJpa d where d.locataireId = :locataire and d.code in :codes";
    private static final String AVEC_ALLERGENE = """
            select d.id from DenreeJpa d join d.allergenes a where d.locataireId = :locataire and a.allergeneId = :allergene
            """;
    private static final String PROPOSEES = """
            select d from DenreeJpa d where d.locataireId = :locataire and d.estActive = true
              and (lower(d.nom) like :motif escape '!' or lower(d.code) like :motif escape '!')
            order by lower(d.nom), d.code, d.id
            """;

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RepertoireDenreesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DenreeRepertorieeVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        if (identifiants.isEmpty()) {
            return List.of();
        }
        if (identifiants.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        portee.appliquer(locataire);
        return entites.createQuery(PAR_IDENTIFIANTS, DenreeJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("ids", identifiants).getResultList().stream().map(RepertoireDenreesAdaptateur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> contenantAllergene(LocataireId locataire, String allergeneId) {
        portee.appliquer(locataire);
        List<UUID> contenant = entites.createQuery(AVEC_ALLERGENE, UUID.class).setParameter("locataire", locataire.valeur())
                .setParameter("allergene", UUID.fromString(allergeneId)).setMaxResults(IDENTIFIANTS_MAX + 1).getResultList();
        if (contenant.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        return new HashSet<>(contenant);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DenreeRepertorieeVue> parCodes(LocataireId locataire, Set<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        if (codes.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        portee.appliquer(locataire);
        return entites.createQuery(PAR_CODES, DenreeJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("codes", codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).collect(Collectors.toSet()))
                .getResultList().stream().map(RepertoireDenreesAdaptateur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DenreeRepertorieeVue> rechercher(LocataireId locataire, String texte) {
        portee.appliquer(locataire);
        return entites.createQuery(PROPOSEES, DenreeJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("motif", DenreeLectureAdaptateur.motif(texte)).setMaxResults(PROPOSITIONS_MAX).getResultList()
                .stream().map(RepertoireDenreesAdaptateur::vue).toList();
    }

    private static DenreeRepertorieeVue vue(DenreeJpa denree) {
        return new DenreeRepertorieeVue(denree.id(), denree.fiche().code(), denree.fiche().nom(), denree.fiche().estActive(),
                denree.fiche().categorieId(), denree.unitePrincipaleId(),
                denree.conversions().stream().collect(Collectors.toMap(ConversionUniteJpa::uniteId, ConversionUniteJpa::facteur)),
                denree.allergenes().stream().collect(Collectors.toMap(AllergeneDenreeJpa::allergeneId, AllergeneDenreeJpa::presence)),
                nutrition(denree));
    }

    /** Valeurs nutritives déclarées (VF-05b) : absentes tant qu'aucune base n'est déclarée. */
    private static Optional<NutritionRepertorieeVue> nutrition(DenreeJpa denree) {
        DenreeJpa.Nutrition declaree = denree.nutrition();
        if (declaree.base() == null) {
            return Optional.empty();
        }
        Optional<PortionVue> portion = Optional.ofNullable(declaree.portionValeur())
                .map(valeur -> new PortionVue(valeur, declaree.portionUniteId()));
        return Optional.of(new NutritionRepertorieeVue(declaree.base(), portion, denree.nutriments().stream()
                .collect(Collectors.toMap(NutrimentDenreeJpa::nutriment, NutrimentDenreeJpa::quantite))));
    }
}
