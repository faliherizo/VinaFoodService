package ca.vinaitsolution.vinafoodservice.audit.application;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.ExporterJournalCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.JournaliserModificationCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.ExporterJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.LireVersionsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerJournalRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.VerifierChaineRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.LireVersionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerJournalGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.VerifierChaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.FichierJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VersionJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.ExportJournalTropVolumineux;
import ca.vinaitsolution.vinafoodservice.audit.doublure.JournalFabrique;
import ca.vinaitsolution.vinafoodservice.audit.doublure.JournalMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Journal de configuration (MT-05) : journalisation chaînée, consultation, versions et écarts, vérification, export de preuve. */
class JournalApplicationTest {

    private static final Optional<LocalDate> JOUR = Optional.of(LocalDate.parse("2026-11-12"));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final JournalMemoire memoire = new JournalMemoire();
    private final AtomicReference<Instant> maintenant = new AtomicReference<>(JournalFabrique.LE);
    private final JournaliserModificationGestionnaire journaliser = new JournaliserModificationGestionnaire(memoire, horloge(),
            JournalFabrique.EMPREINTE::apply);
    private final VerifierChaineGestionnaire verification = new VerifierChaineGestionnaire(memoire, JournalFabrique.EMPREINTE::apply);
    private final FormatJournal texte = new FormatJournal() {
        @Override
        public String format() {
            return "CSV";
        }

        @Override
        public byte[] produire(List<EntreeJournalVue> entrees, VerificationChaineVue resultat) {
            return (entrees.size() + ";" + resultat.estIntegre()).getBytes(StandardCharsets.UTF_8);
        }
    };

    @Test
    void doitJournaliserChaqueModificationEnVersionSuivanteDeSonObjet() {
        // Arrange
        journaliser("referentiel.catalogue.creer", "c-1", Map.of("code", "programme"));

        // Act
        long rang = journaliser("referentiel.catalogue.modifier", "c-1", Map.of("code", "programmes"));

        // Assert
        assertThat(rang).isEqualTo(2);
        assertThat(memoire.versions(locataire, "referentiel.catalogue", "c-1", new Pagination(1, 10)).elements())
                .extracting(EntreeJournalVue::version).containsExactly(2, 1);
    }

    @Test
    void doitListerLeJournalFiltre() {
        // Arrange
        journaliser("referentiel.catalogue.creer", "c-1", Map.of());
        journaliser("analytique.indicateur.creer", "i-1", Map.of());

        // Act
        Page<EntreeJournalVue> page = new ListerJournalGestionnaire(memoire).traiter(new ListerJournalRequete(locataire,
                new CriteresJournal(Optional.of("analytique"), Optional.empty(), Optional.empty(), JOUR, JOUR), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().extracting(EntreeJournalVue::objet).isEqualTo("i-1");
    }

    @Test
    void doitRefuserUnePeriodeInverseeOuTropLongue() {
        // Arrange
        ListerJournalGestionnaire liste = new ListerJournalGestionnaire(memoire);
        CriteresJournal longue = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(LocalDate.parse("2026-01-01")),
                Optional.of(LocalDate.parse("2027-01-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> liste.traiter(new ListerJournalRequete(locataire, longue,
                        new Pagination(1, 20))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("fin", "audit.journal.periode-invalide"));
    }

    @Test
    void doitListerDepuisUnDebutSansFin() {
        // Arrange
        journaliser("a.b.c", "o", Map.of());
        CriteresJournal ouverte = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(), JOUR, Optional.empty());

        // Act
        Page<EntreeJournalVue> page = new ListerJournalGestionnaire(memoire).traiter(new ListerJournalRequete(locataire, ouverte,
                new Pagination(1, 20)));

        // Assert
        assertThat(page.total()).isEqualTo(1);
    }

    @Test
    void doitListerJusquAUneFinSansDebut() {
        // Arrange
        journaliser("a.b.c", "o", Map.of());
        CriteresJournal ouverte = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), JOUR);

        // Act
        Page<EntreeJournalVue> page = new ListerJournalGestionnaire(memoire).traiter(new ListerJournalRequete(locataire, ouverte,
                new Pagination(1, 20)));

        // Assert
        assertThat(page.total()).isEqualTo(1);
    }

    @Test
    void doitRefuserUneFinAvantLeDebut() {
        // Arrange
        CriteresJournal inversee = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(), JOUR,
                Optional.of(LocalDate.parse("2026-11-11")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ListerJournalGestionnaire(memoire).traiter(
                new ListerJournalRequete(locataire, inversee, new Pagination(1, 20))));
    }

    @Test
    void doitDecrireLEcartDeChaqueVersionAvecLaPrecedente() {
        // Arrange
        journaliser("analytique.indicateur.creer", "i-1", Map.of("formule.multiplicateur", "1000", "code", "sesame"));
        journaliser("analytique.indicateur.reviser", "i-1", Map.of("formule.multiplicateur", "100", "code", "sesame"));
        journaliser("analytique.indicateur.reviser", "i-1", Map.of("formule.multiplicateur", "100", "formule.etats[0]", "e"));

        // Act
        Page<VersionJournalVue> versions = versions(new Pagination(1, 2));

        // Assert
        assertThat(versions.elements()).extracting(version -> version.entree().version()).containsExactly(3, 2);
        assertThat(versions.elements().get(0).ecarts()).extracting(VersionJournalVue.Ecart::chemin, VersionJournalVue.Ecart::nature)
                .containsExactly(tuple("code", "RETRAIT"),
                        tuple("formule.etats[0]", "AJOUT"));
        assertThat(versions.elements().get(1).ecarts()).singleElement().satisfies(ecart -> {
            assertThat(ecart.nature()).isEqualTo("MODIFICATION");
            assertThat(ecart.avant()).contains("1000");
            assertThat(ecart.apres()).contains("100");
        });
        assertThat(versions(new Pagination(2, 2)).elements()).singleElement().extracting(VersionJournalVue::ecarts)
                .asInstanceOf(InstanceOfAssertFactories.LIST).isEmpty();
    }

    @Test
    void doitExigerLaFamilleEtLObjetDesVersions() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new LireVersionsGestionnaire(memoire).traiter(
                        new LireVersionsRequete(locataire, Optional.of(" "), Optional.empty(), new Pagination(1, 20))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("famille", "audit.journal.famille-requise"),
                        new ErreurChamp("objet", "audit.journal.objet-requis"));
    }

    @Test
    void doitDeclarerIntegreUneChaineSurPlusieursPages() {
        // Arrange
        IntStream.rangeClosed(1, Pagination.TAILLE_MAXIMALE + 1).forEach(rang -> journaliser("a.b.c", "o" + rang, Map.of()));

        // Act
        Optional<VerificationChaineVue> resultat = verification.traiter(new VerifierChaineRequete(locataire));

        // Assert
        assertThat(resultat).contains(new VerificationChaineVue(true, Pagination.TAILLE_MAXIMALE + 1L, Optional.empty()));
        assertThat(verification.traiter(new VerifierChaineRequete(new LocataireId(UUID.randomUUID()))))
                .contains(new VerificationChaineVue(true, 0, Optional.empty()));
    }

    @Test
    void doitSignalerLePremierRangAltere() {
        // Arrange
        journaliser("a.b.c", "o", Map.of("v", "1"));
        journaliser("a.b.c", "o", Map.of("v", "2"));
        EntreeJournalConfiguration seconde = new EntreeJournalConfiguration(locataire, 2, JournalFabrique.LE,
                JournalFabrique.modification("a.b.c", "o", Map.of("v", "falsifiée")), 2,
                new EntreeJournalConfiguration.Chainage("x", "y"));
        memoire.remplacer(seconde);

        // Act
        Optional<VerificationChaineVue> resultat = verification.traiter(new VerifierChaineRequete(locataire));

        // Assert
        assertThat(resultat).contains(new VerificationChaineVue(false, 2, Optional.of(2L)));
    }

    @Test
    void doitExporterLaPeriodeAvecLaVerification() {
        // Arrange
        journaliser("a.b.c", "o", Map.of());

        // Act
        FichierJournalVue fichier = exporteur().traiter(new ExporterJournalCommande(locataire, JOUR, JOUR, Optional.of("csv")));

        // Assert
        assertThat(fichier.nom()).isEqualTo("journal-configuration-2026-11-12_2026-11-12");
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo("1;true");
        assertThat(fichier).isEqualTo(new FichierJournalVue(fichier.nom(), "CSV", "1;true".getBytes(StandardCharsets.UTF_8)))
                .hasSameHashCodeAs(new FichierJournalVue(fichier.nom(), "CSV", "1;true".getBytes(StandardCharsets.UTF_8)))
                .isNotEqualTo(new FichierJournalVue("autre", "CSV", fichier.contenu()))
                .isNotEqualTo(new FichierJournalVue(fichier.nom(), "JSON", fichier.contenu()))
                .isNotEqualTo(new FichierJournalVue(fichier.nom(), "CSV", new byte[0])).isNotEqualTo("fichier");
        assertThat(fichier.toString()).isEqualTo("FichierJournalVue[journal-configuration-2026-11-12_2026-11-12, CSV, 6 octets]");
    }

    @Test
    void doitExporterToutesLesPagesDeLaPeriode() {
        // Arrange
        IntStream.rangeClosed(1, Pagination.TAILLE_MAXIMALE + 1).forEach(rang -> journaliser("a.b.c", "o" + rang, Map.of()));

        // Act
        FichierJournalVue fichier = exporteur().traiter(new ExporterJournalCommande(locataire, JOUR, JOUR, Optional.of("csv")));

        // Assert
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo((Pagination.TAILLE_MAXIMALE + 1) + ";true");
    }

    @Test
    void doitExigerLaPeriodeEtUnFormatConnu() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> exporteur().traiter(new ExporterJournalCommande(locataire,
                        Optional.empty(), Optional.empty(), Optional.of("pdf"))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("debut", "audit.journal.debut-requis"), new ErreurChamp("fin", "audit.journal.fin-requise"),
                        new ErreurChamp("format", "audit.journal.format-inconnu"));
    }

    @Test
    void doitRefuserUnExportTropVolumineux() {
        // Arrange
        IntStream.rangeClosed(1, ExporterJournalGestionnaire.MAXIMUM + 1).forEach(rang -> journaliser("a.b.c", "o" + rang,
                Map.of()));

        // Act & Assert
        assertThatExceptionOfType(ExportJournalTropVolumineux.class).isThrownBy(() -> exporteur().traiter(new ExporterJournalCommande(
                locataire, JOUR, JOUR, Optional.of("CSV"))));
    }

    @Test
    void doitRefuserUnExportSansFormat() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> exporteur().traiter(new ExporterJournalCommande(locataire,
                JOUR, JOUR, Optional.empty())));
    }

    private Page<VersionJournalVue> versions(Pagination pagination) {
        return new LireVersionsGestionnaire(memoire).traiter(new LireVersionsRequete(locataire, Optional.of("analytique.indicateur"),
                Optional.of("i-1"), pagination));
    }

    private ExporterJournalGestionnaire exporteur() {
        return new ExporterJournalGestionnaire(memoire, verification, List.of(texte));
    }

    private long journaliser(String domaine, String objet, Map<String, String> contenu) {
        return journaliser.traiter(new JournaliserModificationCommande(locataire, JournalFabrique.modification(domaine, objet, contenu)));
    }

    private Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return maintenant.get();
            }

            @Override
            public LocalDate aujourdhui() {
                return maintenant.get().atZone(ZoneOffset.UTC).toLocalDate();
            }
        };
    }
}
