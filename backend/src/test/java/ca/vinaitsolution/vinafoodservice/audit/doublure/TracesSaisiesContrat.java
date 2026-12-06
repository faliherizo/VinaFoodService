package ca.vinaitsolution.vinafoodservice.audit.doublure;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du journal des saisies (écriture et lecture), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface TracesSaisiesContrat {

    Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    CriteresSaisies TOUT = new CriteresSaisies(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty());

    TracesSaisiesRepository ecriture();

    TracesSaisiesLecture lecture();

    LocataireId locataire();

    LocataireId autreLocataire();

    static TraceSaisie trace(String nature, Optional<UUID> site, String objet, Instant le) {
        return new TraceSaisie(UUID.randomUUID(), nature, new TraceSaisie.Repere(objet, site, Optional.of(LocalDate.of(2026, 12, 3))),
                Optional.of(new BigDecimal("152.5")), new TreeMap<>(Map.of("saisie.nombre", "152.5")),
                new TraceSaisie.Signature(new Acteur("chef"), le));
    }

    @Test
    default void doitRelireUneTraceTelleQuEcrite() {
        // Arrange
        UUID camp = UUID.randomUUID();
        TraceSaisie ecrite = trace("prevision.presence-reelle", Optional.of(camp), camp + "|2026-12-03|diner", LE);
        ecriture().ajouter(locataire(), ecrite);

        // Act
        Page<TraceSaisie> page = lecture().lister(locataire(), TOUT, new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(lue -> {
            assertThat(lue.id()).isEqualTo(ecrite.id());
            assertThat(lue.nature()).isEqualTo(ecrite.nature());
            assertThat(lue.repere()).isEqualTo(ecrite.repere());
            assertThat(lue.valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("152.5"));
            assertThat(lue.contenu()).isEqualTo(ecrite.contenu());
            assertThat(lue.signature()).isEqualTo(ecrite.signature());
        });
    }

    @Test
    default void doitFiltrerParNatureSiteObjetEtPeriodeDeLaPlusRecenteALaPlusAncienne() {
        // Arrange
        UUID camp = UUID.randomUUID();
        TraceSaisie ancienne = trace("prevision.presence-reelle", Optional.of(camp), "objet-a", LE.minusSeconds(86_400 * 3));
        TraceSaisie recente = trace("prevision.presence-reelle", Optional.of(camp), "objet-a", LE);
        ecriture().ajouter(locataire(), ancienne);
        ecriture().ajouter(locataire(), recente);
        ecriture().ajouter(locataire(), trace("production.repas", Optional.of(camp), "objet-a", LE));
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(UUID.randomUUID()), "objet-a", LE));
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(camp), "objet-b", LE));
        CriteresSaisies criteres = new CriteresSaisies(Optional.of("prevision.presence-reelle"), Optional.of(camp), Optional.of("objet-a"),
                Optional.of(LocalDate.of(2026, 12, 1)), Optional.of(LocalDate.of(2026, 12, 5)), Optional.empty());

        // Act
        Page<TraceSaisie> page = lecture().lister(locataire(), criteres, new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).extracting(TraceSaisie::id).containsExactly(recente.id(), ancienne.id());
        assertThat(lecture().lister(locataire(), new CriteresSaisies(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.of(LocalDate.of(2026, 12, 4)), Optional.of(LocalDate.of(2026, 12, 4)), Optional.empty()), new Pagination(1, 10))
                .elements()).isEmpty();
    }

    @Test
    default void doitLimiterALaPorteeDuLecteurSansLesTracesSansSite() {
        // Arrange
        UUID camp = UUID.randomUUID();
        UUID cafeteria = UUID.randomUUID();
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(camp), "a", LE));
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(cafeteria), "b", LE));
        ecriture().ajouter(locataire(), trace("inventaire.compte", Optional.empty(), "c", LE));

        // Act
        Page<TraceSaisie> page = lecture().lister(locataire(), TOUT.limitesA(Optional.of(Set.of(camp))), new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).extracting(trace -> trace.repere().objet()).containsExactly("a");
        assertThat(lecture().lister(locataire(), TOUT.limitesA(Optional.of(Set.of())), new Pagination(1, 10)).total()).isZero();
        assertThat(lecture().lister(locataire(), TOUT, new Pagination(1, 10)).total()).isEqualTo(3);
    }

    @Test
    default void doitPaginerEtIsolerLesTenants() {
        // Arrange
        UUID camp = UUID.randomUUID();
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(camp), "a", LE));
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(camp), "a", LE.plusSeconds(1)));
        ecriture().ajouter(locataire(), trace("prevision.presence-reelle", Optional.of(camp), "a", LE.plusSeconds(2)));
        ecriture().ajouter(autreLocataire(), trace("prevision.presence-reelle", Optional.of(camp), "a", LE));

        // Act
        Page<TraceSaisie> deuxieme = lecture().lister(locataire(), TOUT, new Pagination(2, 2));

        // Assert
        assertThat(deuxieme.elements()).extracting(trace -> trace.signature().le()).containsExactly(LE);
        assertThat(deuxieme.total()).isEqualTo(3);
    }
}
