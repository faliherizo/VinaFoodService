package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ActiviteAccesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Source de la détection d'accès anormaux sur PostgreSQL réel (ADR 0196) : contrat de l'activité lue au journal des accès sous la
 * portée du tenant, publication des seules activités surveillées d'un sujet connu, routes d'export relevées par leur annotation.
 */
@RecordApplicationEvents
class ActiviteAccesPostgresTest extends IntegrationPostgres implements ActiviteAccesContrat {

    /** Corps d'une réponse qui remet un fichier plutôt qu'une représentation JSON. */
    private static final Pattern REMET_UN_FICHIER = Pattern.compile("byte\\[]|StreamingResponseBody|core\\.io\\.Resource");

    /**
     * Téléchargements non comptés comme exports (ADR 0196, angles morts) : chacun remet une seule pièce, un gabarit vide,
     * les lignes qu'un utilisateur vient lui-même de déposer, ou des données de la plateforme plutôt que du tenant.
     */
    private static final Map<String, String> TELECHARGEMENTS_EXCLUS = Map.of(
            "LectureCommandeController#telechargerBonCommande", "un bon de commande à la fois, déjà lisible à l'écran",
            "PiecesJointesDemandeController#telechargerPieceJointeDemande", "une pièce jointe à la fois",
            "ContenuPhotoController#lire", "une photo de recette à la fois",
            "ReceptionCompleteController#contenu", "une photo de non-conformité à la fois (VF-91)",
            "GabaritsRepriseController#telechargerGabaritReprise", "gabarit vide, sans donnée du tenant",
            "RapportLotRepriseController#telechargerRapportLotReprise", "rapport des lignes d'un lot que l'utilisateur a déposé",
            "PrefactureController#exporter", "préfactures de la plateforme, hors tenant");

    @Autowired
    private ActiviteAcces activite;

    @Autowired
    private JournalAcces journal;

    @Autowired
    private ApplicationEvents evenements;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @Override
    public ActiviteAcces activite() {
        return activite;
    }

    /** Posée par le propriétaire pour fixer l'horodatage : l'adaptateur du journal prend celui de l'horloge. */
    @Override
    public void consigner(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet) VALUES (:t, :id, :h, :n, :s)")
                .param("t", locataire.valeur()).param("id", UUID.randomUUID()).param("h", Timestamp.from(horodatage))
                .param("n", nature.name()).param("s", sujet.orElse(null)).update();
    }

    @Test
    void doitPublierLesSeulesActivitesSurveilleesDUnSujetConnu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Optional<SujetUtilisateur> connu = Optional.of(new SujetUtilisateur("jtremblay"));
        List<EvenementAcces> entrees = List.of(
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, connu, Optional.empty(), Optional.empty(), "x"),
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty(), Optional.empty(), Optional.empty(),
                        "identifiant inconnu"),
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, connu, Optional.empty(), Optional.empty(), "x"),
                new EvenementAcces(locataire, EvenementAcces.Nature.EXPORT_DONNEES, connu, Optional.empty(), Optional.empty(), "x"));

        // Act
        entrees.forEach(journal::consigner);

        // Assert
        assertThat(evenements.stream(ActiviteAccesConsignee.class)).containsExactly(
                new ActiviteAccesConsignee(locataire, "jtremblay", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION),
                new ActiviteAccesConsignee(locataire, "jtremblay", ActiviteAccesConsignee.Genre.EXPORT));
    }

    @Test
    void doitAnnoterChaqueRouteDExportDeDonneesDuTenant() {
        // Act
        List<String> annotees = routes.getHandlerMethods().values().stream().map(HandlerMethod::getMethod)
                .filter(methode -> methode.isAnnotationPresent(ExportDonnees.class))
                .map(methode -> methode.getAnnotation(ExportDonnees.class).value()).toList();

        // Assert
        assertThat(annotees).containsExactlyInAnyOrder("audit.journal-configuration", "audit.dossier-preuves", "portabilite.export-complet",
                "finance.controle-prix-csv", "pilotage.rapport-couts-csv", "pilotage.rapport-couts-pdf", "pilotage.anomalies-csv");
    }

    @Test
    void doitAnnoterOuExclureAvecMotifChaqueRouteQuiRemetUnFichier() {
        // Act
        List<String> nonAnnotees = routes.getHandlerMethods().values().stream().map(HandlerMethod::getMethod)
                .filter(methode -> methode.getDeclaringClass().getPackageName().startsWith("ca.vinaitsolution.vinafoodservice"))
                .filter(methode -> REMET_UN_FICHIER.matcher(methode.getGenericReturnType().getTypeName()).find())
                .filter(methode -> !methode.isAnnotationPresent(ExportDonnees.class))
                .map(methode -> methode.getDeclaringClass().getSimpleName() + "#" + methode.getName()).toList();

        // Assert
        assertThat(nonAnnotees).containsExactlyInAnyOrderElementsOf(TELECHARGEMENTS_EXCLUS.keySet());
    }

    @Test
    void doitCompterLActiviteDUnSujetParLIndexDuSujetSousLaRls() throws Exception {
        // Arrange
        LocataireId locataire = volumeDeJournal();

        // Act
        List<String> plan = plan(locataire, false);

        // Assert
        assertThat(String.join("\n", plan)).contains("journal_acces_sujet_ix").doesNotContain("Seq Scan");
    }

    /** 500 sujets, 100 entrées chacun sur sept jours, dans un tenant ; statistiques à jour. */
    static LocataireId volumeDeJournal() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        proprietaire().sql("""
                        INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet)
                        SELECT :t, gen_random_uuid(), now() - (rang * interval '6 seconds'),
                               (ARRAY['CONNEXION_REUSSIE', 'CONNEXION_REFUSEE', 'EXPORT_DONNEES', 'DECONNEXION'])[1 + rang % 4],
                               'sujet-' || (rang % 500)
                        FROM generate_series(1, 50000) rang""").param("t", locataire.valeur()).update();
        proprietaire().sql("ANALYZE identite.journal_acces").update();
        return locataire;
    }

    /**
     * Plan de la requête de constat, sous le rôle applicatif et la portée du tenant (RLS forcée), dans une transaction annulée ;
     * {@code sansIndex} retire l'index du sujet le temps de la transaction (comparaison avant / après, fiche VF-76).
     */
    static List<String> plan(LocataireId locataire, boolean sansIndex) throws Exception {
        try (Connection connexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement instruction = connexion.createStatement()) {
            connexion.setAutoCommit(false);
            if (sansIndex) {
                instruction.execute("DROP INDEX identite.journal_acces_sujet_ix");
            }
            instruction.execute("SET LOCAL ROLE " + ROLE_APPLICATION);
            instruction.execute("SELECT set_config('app.locataire_id', '" + locataire.valeur() + "', true)");
            List<String> lignes = new ArrayList<>();
            try (ResultSet resultat = instruction.executeQuery("EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF, SUMMARY OFF) "
                    + "SELECT count(*), min(horodatage) FROM identite.journal_acces WHERE locataire_id = '" + locataire.valeur()
                    + "' AND horodatage >= now() - interval '15 minutes' AND sujet = 'sujet-7' "
                    + "AND nature IN ('CONNEXION_REFUSEE', 'SECOND_FACTEUR_REFUSE', 'REAUTHENTIFICATION_REFUSEE')")) {
                while (resultat.next()) {
                    lignes.add(resultat.getString(1));
                }
            }
            connexion.rollback();
            return lignes;
        }
    }
}
