package ca.vinaitsolution.vinafoodservice.tarification.api;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ContratReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ErreurLigneReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.LignePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixChargeeReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ListePrixReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.OrganisationReferenceReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ParametresTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.PrixConvenuReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ReferencesTarificationReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.dto.ResumeQuarantaineReponse;
import ca.vinaitsolution.vinafoodservice.tarification.api.mappeur.TarificationMappeur;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ArticleLigneVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ErreurLigneVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixChargeeVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ParametresTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Vues de la tarification en réponses de l'API (VF-03) : chaque champ reporté, une valeur absente devenue nulle. */
class TarificationMappeurTest {

    private static final UUID ID = UUID.randomUUID();
    private static final UUID AUTRE = UUID.randomUUID();
    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);
    private static final Instant INSTANT = Instant.parse("2026-12-01T14:00:00Z");
    private static final ContratVue CONTRAT = new ContratVue(ID, AUTRE, "CA-1", DEBUT, FIN, List.of(AUTRE), 1, "EN_VIGUEUR", 3);

    @Test
    void doitPaginerParDefautLaPremierePageDeVingt() {
        // Act
        Pagination pagination = TarificationMappeur.pagination(null, null);

        // Assert
        assertThat(pagination).isEqualTo(new Pagination(1, 20));
    }

    @Test
    void doitPaginerSelonLaPageEtLaTailleDemandees() {
        // Act
        Pagination pagination = TarificationMappeur.pagination(3, 10);

        // Assert
        assertThat(pagination).isEqualTo(new Pagination(3, 10));
    }

    @Test
    void doitConvertirChaqueElementDeLaPageEtGarderLaNavigation() {
        // Arrange
        Page<Integer> page = new Page<>(List.of(1, 2), 2, 2, 5);

        // Act
        PageReponse<String> reponse = TarificationMappeur.page(page, String::valueOf);

        // Assert
        assertThat(reponse).isEqualTo(new PageReponse<>(List.of("1", "2"), 2, 2, 5, 3));
    }

    @Test
    void doitReporterLesFournisseursEtLesSites() {
        // Arrange
        ReferencesTarificationVue references = new ReferencesTarificationVue(List.of(new ReferenceVue(ID, "DIST", "Distribution")),
                List.of(new ReferenceVue(AUTRE, "CAMP", "Camp")), "SITES");

        // Act
        ReferencesTarificationReponse reponse = TarificationMappeur.references(references);

        // Assert
        assertThat(reponse).isEqualTo(new ReferencesTarificationReponse(List.of(new OrganisationReferenceReponse(ID, "DIST", "Distribution")),
                List.of(new OrganisationReferenceReponse(AUTRE, "CAMP", "Camp")), "SITES"));
    }

    @Test
    void doitReporterLesParametresLeResumeEtLeChargement() {
        // Act
        List<Object> reponses = List.of(TarificationMappeur.parametres(new ParametresTarificationVue(40, 2)),
                TarificationMappeur.resume(new ResumeQuarantaineVue(3, 2, 1)),
                TarificationMappeur.chargee(new ListePrixChargeeVue(ID, "EN_EXAMEN", 9, 2, 0)));

        // Assert
        assertThat(reponses).containsExactly(new ParametresTarificationReponse(40, 2), new ResumeQuarantaineReponse(3, 2, 1),
                new ListePrixChargeeReponse(ID, "EN_EXAMEN", 9, 2, 0));
    }

    @Test
    void doitReporterUneListeRemplaceeEtLaisserNulleLaFinDUneListeEnVigueur() {
        // Arrange
        ListePrixVue remplacee = new ListePrixVue(ID, AUTRE, DEBUT, Optional.of(FIN), "FICHIER", "APPLIQUEE", 9, 0, 0, INSTANT, 1);

        // Act
        List<ListePrixReponse> reponses = List.of(TarificationMappeur.liste(remplacee),
                TarificationMappeur.liste(new ListePrixVue(ID, AUTRE, DEBUT, Optional.empty(), "API", "REJETEE", 9, 0, 2, INSTANT, 0)));

        // Assert
        assertThat(reponses).containsExactly(new ListePrixReponse(ID, AUTRE, DEBUT, FIN, "FICHIER", "APPLIQUEE", 9, 0, 0, INSTANT, 1),
                new ListePrixReponse(ID, AUTRE, DEBUT, null, "API", "REJETEE", 9, 0, 2, INSTANT, 0));
    }

    @Test
    void doitReporterUneLigneReconnueEtSonExamen() {
        // Arrange
        LignePrixVue ligne = new LignePrixVue(2, "DN-1", "12,73", Optional.of(new ArticleLigneVue(ID, AUTRE, "Poulet", "Caisse")),
                Optional.of(BigDecimal.TEN), Optional.of(new BigDecimal("12.73")), Optional.of(new BigDecimal("27.3")), "REJETEE",
                List.of(), Optional.of("Hors contrat"));

        // Act
        LignePrixReponse reponse = TarificationMappeur.ligne(ligne);

        // Assert
        assertThat(reponse).isEqualTo(new LignePrixReponse(2, "DN-1", "12,73", ID, AUTRE, "Poulet", "Caisse", BigDecimal.TEN,
                new BigDecimal("12.73"), new BigDecimal("27.3"), "REJETEE", List.of(), "Hors contrat"));
    }

    @Test
    void doitReporterUneLigneEnErreurSansArticleNiPrix() {
        // Arrange
        LignePrixVue ligne = new LignePrixVue(3, "DN-9", "abc", Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                "EN_ERREUR", List.of(new ErreurLigneVue(Optional.of("prix"), "tarification.ligne.prix-invalide"),
                new ErreurLigneVue(Optional.empty(), "integration.ligne.colonnes")), Optional.empty());

        // Act
        LignePrixReponse reponse = TarificationMappeur.ligne(ligne);

        // Assert
        assertThat(reponse).isEqualTo(new LignePrixReponse(3, "DN-9", "abc", null, null, null, null, null, null, null, "EN_ERREUR",
                List.of(new ErreurLigneReponse("prix", "tarification.ligne.prix-invalide"),
                        new ErreurLigneReponse(null, "integration.ligne.colonnes")), null));
    }

    @Test
    void doitReporterUnContratListeSansSesPrixConvenus() {
        // Act
        ContratReponse reponse = TarificationMappeur.contrat(CONTRAT);

        // Assert
        assertThat(reponse).isEqualTo(new ContratReponse(ID, AUTRE, "CA-1", DEBUT, FIN, List.of(AUTRE), 1, "EN_VIGUEUR", 3, null));
    }

    @Test
    void doitReporterLaFicheDUnContratAvecSesPrixConvenus() {
        // Arrange
        ContratDetailVue fiche = new ContratDetailVue(CONTRAT, List.of(new PrixConvenuVue(AUTRE, "DN-1", "Poulet", "Caisse",
                new BigDecimal("18.2500"), new BigDecimal("2.50"))));

        // Act
        ContratReponse reponse = TarificationMappeur.contrat(fiche);

        // Assert
        assertThat(reponse).isEqualTo(new ContratReponse(ID, AUTRE, "CA-1", DEBUT, FIN, List.of(AUTRE), 1, "EN_VIGUEUR", 3,
                List.of(new PrixConvenuReponse(AUTRE, "DN-1", "Poulet", "Caisse", new BigDecimal("18.2500"), new BigDecimal("2.50")))));
    }
}
