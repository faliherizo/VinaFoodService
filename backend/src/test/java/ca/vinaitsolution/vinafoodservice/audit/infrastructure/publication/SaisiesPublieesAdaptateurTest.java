package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesContrat;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Saisies tracées publiées aux autres modules (VF-31, VF-34b, EF-63) sur PostgreSQL réel : celles de chaque site demandé sur la
 * fenêtre, en une lecture, de la plus ancienne à la plus récente ; un site mal formé ne rend rien ; au-delà de la borne d'un site, un
 * refus explicite.
 */
class SaisiesPublieesAdaptateurTest extends IntegrationPostgres {

    private static final Instant LE = TracesSaisiesContrat.LE;

    @Autowired
    private SaisiesPubliees publiees;
    @Autowired
    private TracesSaisiesRepository traces;
    @Autowired
    private EntityManagerFactory fabrique;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();
    private final UUID chantier = UUID.randomUUID();

    @Test
    void doitPublierLesSaisiesDeChaqueSiteSurLaFenetreDeLaPlusAncienneALaPlusRecente() {
        // Arrange
        saisiesDeTroisSites();

        // Act
        Map<String, List<SaisiePublieeVue>> saisies = publiees.saisies(locataire, fenetreDesDeuxSites());

        // Assert
        assertThat(saisies).containsOnlyKeys(camp.toString(), chantier.toString());
        assertThat(saisies.get(camp.toString())).extracting(SaisiePublieeVue::objet).containsExactly("a", "b");
        assertThat(saisies.get(chantier.toString())).extracting(SaisiePublieeVue::objet).containsExactly("c");
        SaisiePublieeVue premiere = saisies.get(camp.toString()).getFirst();
        assertThat(premiere.valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("152.5"));
        assertThat(premiere.jour()).isPresent();
        assertThat(premiere.auteur().sujet()).isEqualTo("chef");
    }

    @Test
    void doitPublierLesSaisiesDeTousLesSitesEnUneRequete() {
        // Arrange
        saisiesDeTroisSites();
        Statistics mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        mesures.clear();

        // Act
        publiees.saisies(locataire, fenetreDesDeuxSites());

        // Assert
        long requetes = mesures.getPrepareStatementCount();
        mesures.setStatisticsEnabled(false);
        assertThat(requetes).isOne();
    }

    /** Camp : « a », « b » dans la fenêtre et « hors » après ; chantier : « c » ; un troisième site non demandé : « x ». */
    private void saisiesDeTroisSites() {
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "b", LE));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "a", LE.minusSeconds(60)));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "hors", LE.plusSeconds(60)));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(chantier), "c", LE));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(UUID.randomUUID()), "x", LE));
    }

    private SaisiesPubliees.Fenetre fenetreDesDeuxSites() {
        return new SaisiesPubliees.Fenetre(Set.of(camp.toString(), chantier.toString()), LE.minusSeconds(3_600), LE.plusSeconds(1));
    }

    @Test
    void doitNeRienRendrePourDesSitesMalFormes() {
        // Act
        Map<String, List<SaisiePublieeVue>> saisies = publiees.saisies(locataire, new SaisiesPubliees.Fenetre(Set.of("camp"),
                LE.minusSeconds(60), LE));

        // Assert
        assertThat(saisies).isEmpty();
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBorneDUnSite() {
        // Arrange
        proprietaire().sql("INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, contenu, auteur, saisie_le) "
                        + "SELECT :t, gen_random_uuid(), 'prevision.presence-reelle', 'o' || n, :site, '{}'::jsonb, 'volume', :le "
                        + "FROM generate_series(0, :borne) AS n")
                .param("t", locataire.valeur()).param("site", camp).param("le", Timestamp.from(LE))
                .param("borne", SaisiesPubliees.SAISIES_MAX).update();
        SaisiesPubliees.Fenetre fenetre = new SaisiesPubliees.Fenetre(Set.of(camp.toString(), UUID.randomUUID().toString()),
                LE.minusSeconds(60), LE.plusSeconds(60));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> publiees.saisies(locataire, fenetre))
                .withMessageContaining("au plus " + SaisiesPubliees.SAISIES_MAX);
    }
}
