package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.RecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.VersionRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.mappeur.RecetteVueMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Projections du bottin : filtres et pagination en base, par une requête JPQL au texte fixe et entièrement paramétrée (un filtre
 * absent est neutralisé par son indicateur, jamais par concaténation). La version affichée d'une recette est l'active, sinon le
 * brouillon ; le filtre d'allergène écarte les recettes dont la version affichée emploie une denrée exclue.
 */
@Component
public class RecetteLectureAdaptateur implements RecetteLecture {

    private static final UUID AUCUN = new UUID(0, 0);
    private static final String ACTIVE = """
            exists (select 1 from VersionRecetteJpa a where a.locataireId = r.locataireId and a.recetteId = r.id and a.etat = 'ACTIVE')
            """;
    private static final String BROUILLON = """
            exists (select 1 from VersionRecetteJpa b where b.locataireId = r.locataireId and b.recetteId = r.id and b.etat = 'BROUILLON')
            """;
    private static final String FILTRES = " from RecetteJpa r where r.locataireId = :locataire"
            + " and (:sansRecherche = true or r.nomNormalise like :motif escape '!')"
            + " and (:tousTypes = true or r.typePlatId = :typePlat)"
            + " and (:tousEtats = true or (:etat = 'BROUILLON' and not " + ACTIVE + ")"
            + "      or (:etat = 'ACTIVE' and " + ACTIVE + " and not " + BROUILLON + ")"
            + "      or (:etat = 'PROPOSEE' and " + ACTIVE + " and " + BROUILLON + "))"
            + " and (:sansExclusion = true or not exists (select 1 from VersionRecetteJpa v join v.ingredients i"
            + "      where v.locataireId = r.locataireId and v.recetteId = r.id and i.denreeId in :exclues"
            + "      and (v.etat = 'ACTIVE' or (v.etat = 'BROUILLON' and not " + ACTIVE + "))))";
    private static final String PAGE = "select r" + FILTRES + " order by r.nomNormalise, r.id";
    private static final String TOTAL = "select count(r)" + FILTRES;

    private final RecetteDepot recettes;
    private final VersionRecetteDepot versions;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RecetteLectureAdaptateur(RecetteRepositoryAdaptateur.Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.recettes = depots.recettes();
        this.versions = depots.versions();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RecetteResumeVue> recettes(LocataireId locataire, CriteresRecettes criteres, Pagination pagination) {
        portee.appliquer(locataire);
        List<RecetteJpa> lignes = parametrer(entites.createQuery(PAGE, RecetteJpa.class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = parametrer(entites.createQuery(TOTAL, Long.class), locataire, criteres).getSingleResult();
        Map<UUID, List<VersionRecetteJpa>> parRecette = lignes.isEmpty() ? Map.of()
                : versions.findByLocataireIdAndRecetteIdIn(locataire.valeur(), lignes.stream().map(ligne -> ligne.cle().id()).toList())
                .stream().collect(Collectors.groupingBy(version -> version.cle().recetteId()));
        return new Page<>(lignes.stream().map(ligne -> RecetteVueMappeur.resume(ligne, parRecette.get(ligne.cle().id()))).toList(),
                pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RecetteVue> recette(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        return recettes.findByLocataireIdAndId(locataire.valeur(), recette.valeur()).map(ligne -> RecetteVueMappeur.recette(ligne,
                versions.findByLocataireIdAndRecetteIdOrderByNumero(locataire.valeur(), recette.valeur())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionLueVue> version(LocataireId locataire, RecetteId recette, int numero) {
        portee.appliquer(locataire);
        return versions.findByLocataireIdAndRecetteIdAndNumero(locataire.valeur(), recette.valeur(), numero)
                .map(RecetteVueMappeur::version);
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, CriteresRecettes criteres) {
        Set<UUID> exclues = criteres.denreesExclues().filter(denrees -> !denrees.isEmpty()).orElse(Set.of(AUCUN));
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("sansRecherche", criteres.recherche().isEmpty())
                .setParameter("motif", criteres.recherche().map(RecetteLectureAdaptateur::motif).orElse("%"))
                .setParameter("tousTypes", criteres.typePlat().isEmpty())
                .setParameter("typePlat", criteres.typePlat().orElse(AUCUN))
                .setParameter("tousEtats", criteres.etat().isEmpty())
                .setParameter("etat", criteres.etat().map(EtatRecette::name).orElse(""))
                .setParameter("sansExclusion", criteres.denreesExclues().map(Set::isEmpty).orElse(true))
                .setParameter("exclues", exclues);
    }

    /** Contient le texte normalisé comme le mets (minuscules, espaces réduits) ; {@code %}, {@code _} et {@code !} échappés. */
    static String motif(String recherche) {
        String normalise = Normalizer.normalize(recherche.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return "%" + normalise.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
