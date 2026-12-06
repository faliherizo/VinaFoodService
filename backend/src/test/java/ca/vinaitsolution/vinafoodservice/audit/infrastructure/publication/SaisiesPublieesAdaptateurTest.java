package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesContrat;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Saisies tracées publiées aux autres modules (VF-31, EF-63) sur PostgreSQL réel : celles d'un site sur la fenêtre, de la plus
 * ancienne à la plus récente ; un site mal formé ne rend rien ; au-delà de la borne, un refus explicite.
 */
class SaisiesPublieesAdaptateurTest extends IntegrationPostgres {

    private static final Instant LE = TracesSaisiesContrat.LE;

    @Autowired
    private SaisiesPubliees publiees;
    @Autowired
    private TracesSaisiesRepository traces;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();

    @Test
    void doitPublierLesSaisiesDuSiteSurLaFenetreDeLaPlusAncienneALaPlusRecente() {
        // Arrange
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "b", LE));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "a", LE.minusSeconds(60)));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp), "hors", LE.plusSeconds(60)));
        traces.ajouter(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(UUID.randomUUID()), "x", LE));

        // Act
        List<SaisiePublieeVue> saisies = publiees.saisies(locataire, new SaisiesPubliees.Fenetre(camp.toString(), LE.minusSeconds(3_600),
                LE.plusSeconds(1)));

        // Assert
        assertThat(saisies).extracting(SaisiePublieeVue::objet).containsExactly("a", "b");
        assertThat(saisies.getFirst().valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("152.5"));
        assertThat(saisies.getFirst().jour()).isPresent();
        assertThat(saisies.getFirst().auteur().sujet()).isEqualTo("chef");
    }

    @Test
    void doitNeRienRendrePourUnSiteMalForme() {
        // Act
        List<SaisiePublieeVue> saisies = publiees.saisies(locataire, new SaisiesPubliees.Fenetre("camp", LE.minusSeconds(60), LE));

        // Assert
        assertThat(saisies).isEmpty();
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBorne() {
        // Arrange
        proprietaire().sql("INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, contenu, auteur, saisie_le) "
                        + "SELECT :t, gen_random_uuid(), 'prevision.presence-reelle', 'o' || n, :site, '{}'::jsonb, 'volume', :le "
                        + "FROM generate_series(0, :borne) AS n")
                .param("t", locataire.valeur()).param("site", camp).param("le", Timestamp.from(LE))
                .param("borne", SaisiesPubliees.SAISIES_MAX).update();
        SaisiesPubliees.Fenetre fenetre = new SaisiesPubliees.Fenetre(camp.toString(), LE.minusSeconds(60), LE.plusSeconds(60));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> publiees.saisies(locataire, fenetre))
                .withMessageContaining("au plus " + SaisiesPubliees.SAISIES_MAX);
    }
}
