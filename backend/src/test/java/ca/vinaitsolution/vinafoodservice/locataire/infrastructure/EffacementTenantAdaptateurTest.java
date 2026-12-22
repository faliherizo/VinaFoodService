package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.empreinte.adaptateur.EmpreinteAttestationAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesSauvegardes;
import ca.vinaitsolution.vinafoodservice.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Fonction {@code locataire.detruire_tenant} (ADR 0017) sur PostgreSQL réel : toutes les lignes du tenant suspendu détruites, ordre
 * des clés étrangères respecté, autre tenant intact (CA-3) ; tenant
 * actif et absence de portée plateforme refusés.
 */
class EffacementTenantAdaptateurTest extends IntegrationPostgres {

    /** Journal des saisies et anomalies : détruits avec le tenant et repris dans son export (VF-39). */
    /** Tables à {@code locataire_id} du catalogue, celles que l'export parcourt : une table détruite doit aussi y être exportée. */
    private static final String TABLES_DU_TENANT = "SELECT c.table_schema || '.' || c.table_name FROM information_schema.columns c "
            + "JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name "
            + "WHERE c.column_name = 'locataire_id' AND t.table_type = 'BASE TABLE' AND c.table_schema NOT IN ('public', 'locataire')";
    private static final List<String> TABLES_ANOMALIES = List.of("audit.trace_saisie", "pilotage.traitement_anomalie",
            "pilotage.reglage_anomalie", "pilotage.parametres_anomalies");

    /**
     * Paramètres, accusés, abonnements et avis des alertes (VF-50) ; canaux courriel consentis et plafond des courriels (VF-59) :
     * détruits avec le tenant et repris dans son export.
     */
    private static final List<String> TABLES_ALERTES = List.of("pilotage.parametres_alertes", "pilotage.reglage_alerte",
            "pilotage.niveau_critique", "pilotage.accuse_alerte", "pilotage.abonnement_alerte", "pilotage.avis_alerte",
            "pilotage.canal_courriel_avis", "pilotage.parametres_courriels_avis");

    @Autowired
    private EffacementTenant effacement;

    @Autowired
    private JdbcClient applicatif;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private RecetteRepository recettes;

    @Test
    void doitDetruireToutesLesLignesDuTenantSuspenduEtEpargnerLesAutres() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        UUID epargne = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "detr-85041299");
        TenantExporte.preparer(mvc, epargne, "epar-85041299");
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(decompte).containsEntry("referentiel.catalogue", 1L).containsKey("identite.utilisateur")
                .doesNotContainKey("locataire.locataire");
        assertThat(compter("referentiel.catalogue", detruit)).isZero();
        assertThat(compter("identite.utilisateur", detruit)).isZero();
        assertThat(compter("referentiel.catalogue", epargne)).isEqualTo(1);
        assertThat(proprietaire().sql("SELECT motif_suspension FROM locataire.locataire WHERE locataire_id = :l").param("l", detruit)
                .query(String.class).single()).isEqualTo("Données détruites (MT-09 b)");
    }

    @Test
    void doitDetruireLesRecettesActivesEtRemplaceesEtLesSubstitutsDUnGabaritMalgreLeurImmuabilite() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "recd-85041299");
        recetteRemplaceePuisActive(new LocataireId(detruit));
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(decompte).containsEntry("recette.version_recette", 2L).containsKey("recette.ingredient");
        assertThat(compter("recette.ingredient", detruit)).isZero();
        assertThat(compter("recette.substitut", detruit)).isZero();
        assertThat(compter("recette.recette", detruit)).isZero();
    }

    @Test
    void doitDetruireLesTracesDeSaisieLesTraitementsEtLesParametresDesAnomaliesEtLesExporter() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "anod-85041299");
        anomaliesTraitees(detruit);
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(proprietaire().sql(TABLES_DU_TENANT).query(String.class).list()).containsAll(TABLES_ANOMALIES);
        assertThat(decompte).containsEntry("audit.trace_saisie", 1L).containsEntry("pilotage.traitement_anomalie", 1L)
                .containsEntry("pilotage.reglage_anomalie", 1L).containsEntry("pilotage.parametres_anomalies", 1L);
        assertThat(TABLES_ANOMALIES).allSatisfy(table -> assertThat(compter(table, detruit)).as(table).isZero());
    }

    @Test
    void doitDetruireLesParametresAccusesAbonnementsEtAvisDesAlertesEtLesExporter() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "aled-85041299");
        alertesSuivies(detruit);
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(applicatif.sql(TABLES_DU_TENANT).query(String.class).list()).containsAll(TABLES_ALERTES);
        assertThat(TABLES_ALERTES).allSatisfy(table -> assertThat(decompte).as(table).containsEntry(table, 1L));
        assertThat(TABLES_ALERTES).allSatisfy(table -> assertThat(compter(table, detruit)).as(table).isZero());
    }

    @Test
    void doitRefuserLaDestructionDUnTenantActif() throws Exception {
        // Arrange
        UUID actif = UUID.randomUUID();
        TenantExporte.preparer(mvc, actif, "ACTI85041299");

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> effacement.effacer(new LocataireId(actif)));
    }

    @Test
    void doitRefuserLaDestructionHorsPorteePlateforme() {
        // Arrange
        UUID locataire = UUID.randomUUID();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat ->
                applicatif.sql("SELECT locataire.detruire_tenant(:l)").param("l", locataire).query().singleRow()));
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        EmpreinteAttestationAdaptateur inconnu = new EmpreinteAttestationAdaptateur("SHA-999");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.sha256("contenu"));
    }

    @Test
    void doitCalculerLEmpreinteSha256EtRetenirLaRetentionParDefaut() {
        // Act
        String empreinte = new EmpreinteAttestationAdaptateur(EmpreinteAttestationAdaptateur.SHA_256).sha256("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(new ProprietesSauvegardes(null).retention()).isEqualTo(Duration.ofDays(35));
    }

    /** Version 1 remplacée puis version 2 active : leurs lignes sont immuables pour le tenant (ADR 0113). */
    private void recetteRemplaceePuisActive(LocataireId locataire) {
        Recette nouvelle = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), "Poulet");
        recettes.ajouter(nouvelle);
        Recette active = nouvelle.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        recettes.mettreAJour(active, nouvelle.revision().version());
        Recette remplacee = active.ouvrirVersion(RecetteFabrique.modification(2))
                .modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(3))
                .activerBrouillon(RecetteFabrique.modification(4));
        recettes.mettreAJour(remplacee, active.revision().version());
    }

    /** Trace d'une saisie, son anomalie exclue des calculs et un réglage enregistré (VF-31, VF-39). */
    private static void anomaliesTraitees(UUID locataire) {
        UUID site = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le)
                VALUES (:l, gen_random_uuid(), 'prevision.presence', 'objet', :s, DATE '2026-12-01', 120, '{}'::jsonb, 'essai', now())
                """).param("l", locataire).param("s", site).update();
        proprietaire().sql("""
                INSERT INTO pilotage.traitement_anomalie (locataire_id, id, cle, site_id, decision, motif, traite_par, traite_le)
                VALUES (:l, gen_random_uuid(), 'ECART_HORS_NORME:PRESENCE:objet:repere', :s, 'EXCLUE', 'Saisie erronée', 'essai', now())
                """).param("l", locataire).param("s", site).update();
        proprietaire().sql("""
                INSERT INTO pilotage.parametres_anomalies (locataire_id, version, modifie_par, modifie_le) VALUES (:l, 1, 'essai', now())
                """).param("l", locataire).update();
        proprietaire().sql("""
                INSERT INTO pilotage.reglage_anomalie (locataire_id, type, actif, seuil, fenetre)
                VALUES (:l, 'PRIX_RECU_HORS_INTERVALLE', true, 10, 0)
                """).param("l", locataire).update();
    }

    /** Réglage et niveau critique des alertes, accusé, abonnement d'un chef, avis émis, consentement et plafond (VF-14, VF-50, VF-59). */
    private static void alertesSuivies(UUID locataire) {
        UUID site = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO pilotage.parametres_alertes (locataire_id, version, modifie_par, modifie_le) VALUES (:l, 1, 'essai', now())
                """).param("l", locataire).update();
        proprietaire().sql("INSERT INTO pilotage.reglage_alerte (locataire_id, type, actif, seuil) VALUES (:l, 'SURPLUS', true, 1)")
                .param("l", locataire).update();
        proprietaire().sql("""
                INSERT INTO pilotage.niveau_critique (locataire_id, id, denree_id, site_id, quantite)
                VALUES (:l, gen_random_uuid(), gen_random_uuid(), NULL, 20)
                """).param("l", locataire).update();
        proprietaire().sql("""
                INSERT INTO pilotage.accuse_alerte (locataire_id, id, cle, site_id, etat, motif, accuse_par, accuse_le)
                VALUES (:l, gen_random_uuid(), 'SURPLUS:SURPLUS:objet:repere', :s, 'VUE', NULL, 'essai', now())
                """).param("l", locataire).param("s", site).update();
        proprietaire().sql("""
                INSERT INTO pilotage.abonnement_alerte (locataire_id, id, abonne_nature, abonne, site_id, type, modifie_par, modifie_le)
                VALUES (:l, gen_random_uuid(), 'UTILISATEUR', 'chef', :s, 'SURPLUS', 'chef', now())
                """).param("l", locataire).param("s", site).update();
        proprietaire().sql("""
                INSERT INTO pilotage.avis_alerte (locataire_id, id, destinataire, cle, type, site_id, emis_le)
                VALUES (:l, gen_random_uuid(), 'chef', 'SURPLUS:SURPLUS:objet:repere', 'SURPLUS', :s, now())
                """).param("l", locataire).param("s", site).update();
        proprietaire().sql("""
                INSERT INTO pilotage.canal_courriel_avis (locataire_id, id, destinataire, consenti_le, langue, finalite, envois)
                VALUES (:l, gen_random_uuid(), 'chef', now(), 'fr-CA', 'pilotage.avis-alertes.courriel.v1', 0)
                """).param("l", locataire).update();
        proprietaire().sql("""
                INSERT INTO pilotage.parametres_courriels_avis (locataire_id, plafond_quotidien, modifie_par, modifie_le)
                VALUES (:l, 2, 'essai', now())
                """).param("l", locataire).update();
    }

    private static void suspendre(UUID locataire) {
        proprietaire().sql("UPDATE locataire.locataire SET motif_suspension = 'Fin du contrat signé' WHERE locataire_id = :l")
                .param("l", locataire).update();
    }

    private static long compter(String table, UUID locataire) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", locataire).query(Long.class).single();
    }
}
