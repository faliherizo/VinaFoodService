package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsDesSitesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PrevisionsPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesPublieesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Port publié des présences prévues de plusieurs sites (VF-81, ADR 0163) sur PostgreSQL réel (RLS forcée) : pour chaque site, la
 * même prévision que la lecture d'un site ; un nombre de requêtes qui ne dépend pas du nombre de sites ; tenant isolé ; bornes.
 */
class PrevisionsDesSitesPublieesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private PrevisionsDesSitesPubliees desSites;

    @Autowired
    private PrevisionsPubliees dUnSite;

    @Autowired
    private FacteurRepository facteurs;

    @Autowired
    private CatalogueRepository catalogues;

    @Autowired
    private ValeurCatalogueRepository valeurs;

    @Autowired
    private DesignationCatalogueRepository designations;

    @Autowired
    private Horloge horloge;

    @Autowired
    private EntityManagerFactory fabrique;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final List<SiteId> sites = IntStream.range(0, 3).mapToObj(rang -> PrevisionFabrique.site()).toList();
    private LocalDate demain;

    @BeforeEach
    void preparer() {
        demain = horloge.aujourdhui().plusDays(1);
        UUID diner = designerLeDiner(locataire);
        for (int rang = 0; rang < sites.size(); rang++) {
            UUID site = sites.get(rang).valeur();
            cedule(locataire, site, 40 + rang * 10);
            for (int jour = 1; jour <= 7; jour++) {
                presence(locataire, site, new Repas(horloge.aujourdhui().minusDays(jour), diner), 30 + rang * 10);
            }
        }
        facteurs.ajouter(PrevisionFabrique.facteur(locataire, sites.get(1), NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode(demain.toString(), demain.toString(), -15)));
        cedule(new LocataireId(UUID.randomUUID()), sites.getFirst().valeur(), 500);
    }

    @Test
    void doitRendrePourChaqueSiteLaMemePrevisionQueLaLectureDUnSite() {
        // Arrange
        Set<String> demandes = new HashSet<>(textes(sites));
        demandes.add("pas-un-uuid");

        // Act
        Map<String, PresencesPublieesVue> prevues = desSites.presencesPrevues(locataire, demandes, demain, demain);

        // Assert
        assertThat(prevues).containsOnlyKeys(textes(sites));
        prevues.forEach((site, vue) -> assertThat(vue).isEqualTo(dUnSite.presencesPrevues(locataire, site, demain, demain)));
        assertThat(prevues.values()).allSatisfy(vue -> assertThat(vue.repas()).hasSize(1));
    }

    @Test
    void doitLireAutantDeRequetesPourUnSiteQuePourTrois() {
        // Arrange
        long pourUn = requetes(() -> desSites.presencesPrevues(locataire, textes(sites.subList(0, 1)), demain, demain));

        // Act
        long pourTrois = requetes(() -> desSites.presencesPrevues(locataire, textes(sites), demain, demain));

        // Assert
        assertThat(pourTrois).isEqualTo(pourUn);
    }

    @Test
    void doitRendreLesSitesSansPrevisionPourUnAutreTenant() {
        // Act
        Map<String, PresencesPublieesVue> autreTenant = desSites.presencesPrevues(new LocataireId(UUID.randomUUID()), textes(sites),
                demain, demain);

        // Assert
        assertThat(autreTenant).containsOnlyKeys(textes(sites))
                .allSatisfy((site, vue) -> {
                    assertThat(vue.typesRepasDesignes()).isFalse();
                    assertThat(vue.repas()).isEmpty();
                });
    }

    @Test
    void doitNeRienRendrePourUnePeriodeInversee() {
        // Act
        Map<String, PresencesPublieesVue> inversee = desSites.presencesPrevues(locataire, textes(sites), demain, demain.minusDays(1));

        // Assert
        assertThat(inversee).isEmpty();
    }

    @Test
    void doitNeRienRendrePourUnePeriodeTropLongue() {
        // Act
        Map<String, PresencesPublieesVue> tropLongue = desSites.presencesPrevues(locataire, textes(sites), demain,
                demain.plusDays(PrevisionsPubliees.JOURS_MAXIMUM));

        // Assert
        assertThat(tropLongue).isEmpty();
    }

    @Test
    void doitNeRienRendreQuandAucunSiteNEstBienForme() {
        // Act
        Map<String, PresencesPublieesVue> malFormes = desSites.presencesPrevues(locataire, Set.of("pas-un-uuid"), demain, demain);

        // Assert
        assertThat(malFormes).isEmpty();
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSites() {
        // Arrange
        Set<String> deuxCentUn = IntStream.range(0, PrevisionsDesSitesPubliees.SITES_MAX + 1)
                .mapToObj(rang -> UUID.randomUUID().toString()).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> desSites.presencesPrevues(locataire, deuxCentUn, demain, demain));
    }

    private long requetes(Supplier<Map<String, PresencesPublieesVue>> lecture) {
        Statistics mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        long avant = mesures.getPrepareStatementCount();
        lecture.get();
        long apres = mesures.getPrepareStatementCount();
        mesures.setStatisticsEnabled(false);
        return apres - avant;
    }

    private static Set<String> textes(List<SiteId> lus) {
        return lus.stream().map(site -> site.valeur().toString()).collect(Collectors.toSet());
    }

    private UUID designerLeDiner(LocataireId tenant) {
        Catalogue catalogue = CatalogueFabrique.catalogue(tenant, "types-repas");
        catalogues.ajouter(catalogue);
        ValeurCatalogue diner = CatalogueFabrique.valeur(catalogue, "DINER");
        valeurs.ajouter(diner);
        designations.enregistrer(new DesignationCatalogue(tenant, new RoleCatalogue(TypesPrevision.ROLE_REPAS), catalogue.id()));
        return diner.id().valeur();
    }

    /** Repas d'un type à un jour. */
    private record Repas(LocalDate jour, UUID type) {
    }

    private void presence(LocataireId tenant, UUID site, Repas repas, int nombre) {
        proprietaire().sql("""
                INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, :type, :nombre, 'essai', now())
                """).param("t", tenant.valeur()).param("site", site).param("jour", repas.jour()).param("type", repas.type())
                .param("nombre", nombre).update();
    }

    private void cedule(LocataireId tenant, UUID site, int effectif) {
        UUID contingent = UUID.randomUUID();
        proprietaire().sql("INSERT INTO prevision.contingent (locataire_id, id, nom, effectif) VALUES (:t, :id, :nom, :effectif)")
                .param("t", tenant.valeur()).param("id", contingent).param("nom", "Équipe " + contingent).param("effectif", effectif)
                .update();
        proprietaire().sql("""
                INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
                VALUES (:t, gen_random_uuid(), :contingent, :site, 7, 7, :arrivee)
                """).param("t", tenant.valeur()).param("contingent", contingent).param("site", site)
                .param("arrivee", horloge.aujourdhui().minusDays(3)).update();
    }
}
