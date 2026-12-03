package ca.vinaitsolution.vinafoodservice.retention.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.ApprouverDispositionCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DefinirDureesCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DemanderDispositionCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.ApprouverDispositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DefinirDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DemanderDispositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ConsulterArchiveRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerArchivesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerDispositionsRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerPurgesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ConsulterArchiveGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerArchivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerDispositionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerPurgesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionDejaApprouvee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionRefusee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;
import ca.vinaitsolution.vinafoodservice.retention.doublure.ArchivageMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.ArchiveMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.DispositionMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.DureesRetentionMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RegistrePurgesMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RetentionFabrique;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Archivage et disposition (MT-08 c : CA-1 à CA-3, règles 1 à 4) sur doublures. */
class ArchivageDispositionTest {

    private static final Acteur ARCHIVISTE = new Acteur("archiviste-1");
    private static final Acteur APPROBATRICE = new Acteur("archiviste-2");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DureesRetentionMemoire politiques = new DureesRetentionMemoire();
    private final RegistrePurgesMemoire registre = new RegistrePurgesMemoire();
    private final ArchivageMemoire archivage = new ArchivageMemoire();
    private final DispositionMemoire dispositions = new DispositionMemoire();
    private final List<String> destructions = new ArrayList<>();

    @Test
    void doitArchiverUneCategorieCliniqueEchueSansJamaisLaDetruire() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of("SEJOURS_CLOS", 3650));
        archivage.rendre(4, 9);

        // Act
        int traitees = purge().traiter(new PurgerCommande(locataire));

        // Assert
        assertThat(traitees).isEqualTo(4);
        assertThat(archivage.demandes()).containsExactly("archiver SEJOURS_CLOS<2025-11-12T03:00:00Z#1000");
        assertThat(destructions).containsExactly("QUARANTAINE_MESSAGES", "JOURNAL_ACCES");
        assertThat(registre()).singleElement().satisfies(vue -> {
            assertThat(vue.cible()).isEqualTo(new PurgeVue.Cible("SEJOURS_CLOS", "CLINIQUE", "ARCHIVAGE"));
            assertThat(vue.acteur()).isEqualTo("tache-planifiee");
        });
    }

    @Test
    void doitArchiverPuisDetruireLesArchivesEchuesDUneCategorieAdministrative() {
        // Arrange
        definir(Map.of("TRACES_MESSAGES", 30), Map.of("TRACES_MESSAGES", 90));
        archivage.rendre(5, 3);

        // Act
        int traitees = purge().traiter(new PurgerCommande(locataire));

        // Assert
        assertThat(traitees).isEqualTo(8);
        assertThat(archivage.demandes()).containsExactly("archiver TRACES_MESSAGES<2026-10-13T03:00:00Z#1000",
                "disposer TRACES_MESSAGES<2026-08-14T03:00:00Z#1000");
        assertThat(destructions).containsExactly("QUARANTAINE_MESSAGES", "JOURNAL_ACCES");
        assertThat(registre()).extracting(vue -> vue.cible().operation(), PurgeVue::detruites)
                .containsExactlyInAnyOrder(tuple("ARCHIVAGE", 5), tuple("DESTRUCTION", 3));
    }

    @Test
    void doitRefuserParChampUneDureeDArchivageHorsBornesOuInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of(), Map.of("SEJOURS_CLOS", 10, "PATIENTS", 90)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("archivages.PATIENTS", "retention.categorie-inconnue"),
                        new ErreurChamp("archivages.SEJOURS_CLOS", "retention.duree-hors-bornes")));
    }

    @Test
    void doitExecuterUneDispositionApprouveeParUneAutrePersonneEtLaConsigner() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of("SEJOURS_CLOS", 3650));
        DispositionId demande = demander("SEJOURS_CLOS");
        archivage.rendre(0, 2500);

        // Act
        int volume = approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), APPROBATRICE));

        // Assert
        assertThat(volume).isEqualTo(2500);
        assertThat(archivage.demandes()).hasSize(3).allMatch(texte -> texte.startsWith("disposer SEJOURS_CLOS<2016-11-14T03:00:00Z"));
        assertThat(registre()).singleElement().satisfies(vue -> {
            assertThat(vue.cible()).isEqualTo(new PurgeVue.Cible("SEJOURS_CLOS", "CLINIQUE", "DISPOSITION"));
            assertThat(vue.acteur()).isEqualTo("archiviste-2");
            assertThat(vue.detruites()).isEqualTo(2500);
        });
        assertThat(new ListerDispositionsGestionnaire(dispositions).traiter(new ListerDispositionsRequete(locataire, new Pagination(1, 20)))
                .elements()).singleElement().satisfies(vue -> assertThat(vue.approbation()).get()
                .extracting(approbation -> approbation.par(), approbation -> approbation.volume())
                .containsExactly("archiviste-2", 2500));
    }

    @Test
    void doitApprouverSansConsignerUneDispositionSansArchiveEchue() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of("SEJOURS_CLOS", 3650));
        DispositionId demande = demander("SEJOURS_CLOS");

        // Act
        int volume = approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), APPROBATRICE));

        // Assert
        assertThat(volume).isZero();
        assertThat(registre()).isEmpty();
    }

    @Test
    void doitRefuserQueLeDemandeurApprouveSaPropreDisposition() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of("SEJOURS_CLOS", 3650));
        DispositionId demande = demander("SEJOURS_CLOS");

        // Act & Assert
        assertThatExceptionOfType(DispositionRefusee.class)
                .isThrownBy(() -> approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), ARCHIVISTE)))
                .extracting(DispositionRefusee::code).isEqualTo(DispositionRefusee.MEME_PERSONNE);
    }

    @Test
    void doitRefuserUneSecondeApprobation() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of("SEJOURS_CLOS", 3650));
        DispositionId demande = demander("SEJOURS_CLOS");
        approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), APPROBATRICE));

        // Act & Assert
        assertThatExceptionOfType(DispositionDejaApprouvee.class)
                .isThrownBy(() -> approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), new Acteur("tiers"))));
    }

    @Test
    void doitRefuserUneDispositionSansDureeDArchivage() {
        // Arrange
        definir(Map.of("SEJOURS_CLOS", 365), Map.of());
        DispositionId demande = demander("SEJOURS_CLOS");

        // Act & Assert
        assertThatExceptionOfType(DispositionRefusee.class)
                .isThrownBy(() -> approbation().traiter(new ApprouverDispositionCommande(locataire, demande.valeur(), APPROBATRICE)))
                .extracting(DispositionRefusee::code).isEqualTo(DispositionRefusee.SANS_ARCHIVAGE);
    }

    @Test
    void doitRefuserUneDispositionInconnueOuDUnAutreTenant() {
        // Arrange
        DispositionId demande = demander("SEJOURS_CLOS");

        // Act & Assert
        assertThatExceptionOfType(DispositionIntrouvable.class).isThrownBy(() -> approbation().traiter(
                new ApprouverDispositionCommande(new LocataireId(UUID.randomUUID()), demande.valeur(), APPROBATRICE)));
    }

    @Test
    void doitRefuserDeDemanderLaDispositionDUneCategorieNonProtegee() {
        // Act & Assert
        assertThatExceptionOfType(DispositionRefusee.class).isThrownBy(() -> demander("TRACES_MESSAGES"))
                .extracting(DispositionRefusee::code).isEqualTo(DispositionRefusee.NON_REQUISE);
    }

    @Test
    void doitRefuserParChampUneCategorieDeDispositionInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> demander("PATIENTS"))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("categorie", "retention.categorie-inconnue")));
    }

    @Test
    void doitListerEtConsulterLArchiveDuTenant() {
        // Arrange
        ArchiveMemoire archive = new ArchiveMemoire(locataire);
        DocumentArchiveVue sejour = new DocumentArchiveVue(UUID.randomUUID(), "CLINIQUE", "SEJOURS_CLOS", UUID.randomUUID(),
                Instant.parse("2024-01-10T10:00:00Z"), RetentionFabrique.MAINTENANT);
        archive.archiver(new ContenuArchiveVue(sejour, "{\"sejour\": {}}"));
        archive.archiver(new ContenuArchiveVue(new DocumentArchiveVue(UUID.randomUUID(), "ADMINISTRATIVE", "NOTIFICATIONS", UUID.randomUUID(),
                Instant.parse("2024-01-10T10:00:00Z"), RetentionFabrique.MAINTENANT), "{}"));

        // Act
        List<DocumentArchiveVue> sejours = new ListerArchivesGestionnaire(archive).traiter(new ListerArchivesRequete(locataire,
                Optional.of("SEJOURS_CLOS"), new Pagination(1, 20))).elements();

        // Assert
        assertThat(sejours).containsExactly(sejour);
        assertThat(new ConsulterArchiveGestionnaire(archive).traiter(new ConsulterArchiveRequete(locataire, sejour.id()))).get()
                .satisfies(contenu -> assertThat(contenu.toString()).doesNotContain("sejour\""));
    }

    private void definir(Map<String, Integer> durees, Map<String, Integer> archivages) {
        new DefinirDureesGestionnaire(politiques).traiter(new DefinirDureesCommande(locataire, durees, archivages, ARCHIVISTE));
    }

    private DispositionId demander(String categorie) {
        return new DemanderDispositionGestionnaire(dispositions, UUID::randomUUID, RetentionFabrique.horloge())
                .traiter(new DemanderDispositionCommande(locataire, Optional.of(categorie), ARCHIVISTE));
    }

    private PurgerGestionnaire purge() {
        return new PurgerGestionnaire(politiques, new PurgerGestionnaire.Operations((tenant, categorie, avant, limite) -> {
            destructions.add(categorie);
            return 0;
        }, archivage), registre, new PurgerGestionnaire.Services(RetentionFabrique.horloge(), UUID::randomUUID));
    }

    private ApprouverDispositionGestionnaire approbation() {
        return new ApprouverDispositionGestionnaire(dispositions, politiques, archivage,
                new ApprouverDispositionGestionnaire.Services(RetentionFabrique.horloge(), UUID::randomUUID, registre));
    }

    private List<PurgeVue> registre() {
        return new ListerPurgesGestionnaire(registre).traiter(new ListerPurgesRequete(locataire, new Pagination(1, 20))).elements();
    }
}
