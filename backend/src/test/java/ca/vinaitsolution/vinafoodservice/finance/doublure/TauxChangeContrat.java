package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du référentiel des taux de change (VF-44, ADR 0172), exécuté contre la doublure et contre PostgreSQL (LSP) : candidats de la
 * date d'effet la plus récente sans dépasser le jour, liste filtrée et paginée du plus récent au plus ancien, isolation des tenants.
 */
public interface TauxChangeContrat {

    Devise USD = new Devise("USD");
    Devise EUR = new Devise("EUR");
    Instant LE = Instant.parse("2026-03-01T14:00:00Z");

    TauxChangeRepository registre();

    TauxChangeLecture lecture();

    LocataireId tenant();

    private static TauxChange taux(LocataireId locataire, Devise devise, LocalDate date, String valeur) {
        return new TauxChange(new TauxChangeId(UUID.randomUUID()), locataire, devise, date, new BigDecimal(valeur),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(new Acteur("admin@exemple.test"), LE)));
    }

    /** Le même taux, ajouté une minute plus tard : à date d'effet égale, c'est lui qui fait foi. */
    private static TauxChange ajouteApres(TauxChange taux) {
        return new TauxChange(taux.id(), taux.locataire(), taux.devise(), taux.dateEffet(), taux.taux(),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(new Acteur("admin@exemple.test"), LE.plusSeconds(60))));
    }

    @Test
    default void doitRendreLesTauxDeLaDateDEffetLaPlusRecenteSansDepasserLeJour() {
        // Arrange
        LocataireId locataire = tenant();
        registre().ajouter(taux(locataire, USD, LocalDate.of(2026, 2, 1), "1.3400"));
        registre().ajouter(taux(locataire, USD, LocalDate.of(2026, 3, 1), "1.35"));
        registre().ajouter(ajouteApres(taux(locataire, USD, LocalDate.of(2026, 3, 1), "1.36")));
        registre().ajouter(taux(locataire, USD, LocalDate.of(2026, 4, 1), "1.40"));
        registre().ajouter(taux(locataire, EUR, LocalDate.of(2026, 3, 5), "1.50"));

        // Act
        List<TauxChange> candidats = registre().candidats(locataire, USD, LocalDate.of(2026, 3, 10));
        Optional<TauxChange> enVigueur = TauxChange.enVigueur(candidats, USD, LocalDate.of(2026, 3, 10));

        // Assert
        assertThat(candidats).hasSize(2).allSatisfy(candidat -> assertThat(candidat.dateEffet()).isEqualTo(LocalDate.of(2026, 3, 1)));
        assertThat(enVigueur).map(TauxChange::taux).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("1.36"));
        assertThat(registre().candidats(locataire, USD, LocalDate.of(2026, 1, 31))).isEmpty();
        assertThat(registre().candidats(locataire, USD, LocalDate.of(2026, 4, 1))).singleElement()
                .satisfies(candidat -> assertThat(candidat.taux()).isEqualByComparingTo("1.40"));
    }

    @Test
    default void doitListerLesTauxDuPlusRecentAuPlusAncienFiltresParDeviseEtPagines() {
        // Arrange
        LocataireId locataire = tenant();
        registre().ajouter(taux(locataire, USD, LocalDate.of(2026, 2, 1), "1.34"));
        registre().ajouter(taux(locataire, USD, LocalDate.of(2026, 3, 1), "1.35"));
        registre().ajouter(ajouteApres(taux(locataire, USD, LocalDate.of(2026, 3, 1), "1.36")));
        registre().ajouter(taux(locataire, EUR, LocalDate.of(2026, 3, 5), "1.5"));

        // Act
        Page<TauxChangeVue> premiere = lecture().taux(locataire, Optional.of(USD), new Pagination(1, 2));
        Page<TauxChangeVue> seconde = lecture().taux(locataire, Optional.of(USD), new Pagination(2, 2));
        Page<TauxChangeVue> toutes = lecture().taux(locataire, Optional.empty(), new Pagination(1, 10));

        // Assert
        assertThat(premiere.total()).isEqualTo(3);
        assertThat(premiere.elements()).extracting(TauxChangeVue::taux).usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("1.36"), new BigDecimal("1.35"));
        assertThat(seconde.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.devise()).isEqualTo("USD");
            assertThat(vue.dateEffet()).isEqualTo(LocalDate.of(2026, 2, 1));
            assertThat(vue.source()).isEqualTo("SAISIE");
            assertThat(vue.ajoutePar()).isEqualTo("admin@exemple.test");
            assertThat(vue.ajouteLe()).isEqualTo(LE);
        });
        assertThat(toutes.elements()).extracting(TauxChangeVue::devise).containsExactly("EUR", "USD", "USD", "USD");
    }

    @Test
    default void doitIsolerLesTauxDeChaqueTenant() {
        // Arrange
        LocataireId locataire = tenant();
        LocataireId autre = tenant();
        registre().ajouter(taux(autre, USD, LocalDate.of(2026, 3, 1), "1.35"));

        // Act
        List<TauxChange> candidats = registre().candidats(locataire, USD, LocalDate.of(2026, 3, 10));
        Page<TauxChangeVue> liste = lecture().taux(locataire, Optional.empty(), new Pagination(1, 10));

        // Assert
        assertThat(candidats).isEmpty();
        assertThat(liste.total()).isZero();
        assertThat(liste.elements()).isEmpty();
    }
}
