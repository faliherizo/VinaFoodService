package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.dialecte.postgresql.adaptateur.ArchiveTenantZipPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Archive du tenant sur PostgreSQL réel (ADR 0016) : toute table à {@code locataire_id} exportée ou exclue nommément (CA-T) 
 * en clair sans colonne chiffrée (CA-2), aucune ligne d'un autre tenant, empreintes du manifeste exactes (CA-1).
 */
class ArchiveTenantZipAdaptateurTest extends IntegrationPostgres {

    private static final String MARQUEUR = "cate-85041299";

    @Autowired
    private ArchiveTenantZipPostgresqlAdaptateur archive;

    @Autowired
    private JsonMapper json;

    @Test
    void doitCouvrirToutesLesTablesDuTenantDuCatalogue() {
        // Arrange
        List<String> catalogue = proprietaire().sql("SELECT DISTINCT c.table_schema || '.' || c.table_name FROM information_schema.columns c "
                + "JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name "
                + "WHERE c.column_name = 'locataire_id' AND t.table_type = 'BASE TABLE' AND c.table_schema NOT IN ('public', 'locataire')")
                .query(String.class).list();

        // Act
        List<String> exportees = archive.tables();

        // Assert
        TreeSet<String> couvertes = new TreeSet<>(exportees);
        couvertes.addAll(ArchiveTenantZipPostgresqlAdaptateur.EXCLUSIONS.keySet());
        assertThat(couvertes).containsAll(catalogue).contains("referentiel.catalogue", "notification.notification", "retention.purge");
    }

    @Test
    void doitRemettreLesDonneesDuTenantSeulement() throws Exception {
        // Arrange
        TenantExporte tenant = TenantExporte.preparer(mvc, UUID.randomUUID(), MARQUEUR);
        TenantExporte autre = TenantExporte.preparer(mvc, UUID.randomUUID(), "autr-90010199");
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();

        // Act
        archive.ecrire(new LocataireId(tenant.locataire()), sortie);

        // Assert
        Map<String, byte[]> fichiers = TenantExporte.fichiers(sortie.toByteArray());
        String catalogues = new String(fichiers.get("referentiel.catalogue.csv"), java.nio.charset.StandardCharsets.UTF_8);
        assertThat(catalogues).contains(tenant.catalogue(), MARQUEUR).doesNotContain(autre.catalogue()).doesNotContain("autr-90010199")
                .doesNotContain(autre.locataire().toString());
        assertThat(fichiers).containsKey("notification.notification.csv");
        assertThat(new String(fichiers.get("notification.notification.csv"), java.nio.charset.StandardCharsets.UTF_8))
                .startsWith("locataire_id,id,type,destinataire,statut,tentatives,motif,preparee,traitee,langue,reference_id,"
                        + "reference_rang\r\n");
        JsonNode manifeste = json.readTree(fichiers.get("manifeste.json"));
        assertThat(manifeste.get("tenant").asString()).isEqualTo(tenant.locataire().toString());
        assertThat(manifeste.get("avertissement").asString()).contains("aucune valeur n'est neutralisée");
        manifeste.get("fichiers").forEach(fichier -> assertThat(fichier.get("sha256").asString()).isEqualTo(sha256(fichiers.get(
                fichier.get("fichier").asString()))));
    }

    @Test
    void doitExporterEnBase64LesOctetsDuFichierDUnLotDeReprise() throws Exception {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID lot = UUID.randomUUID();
        byte[] octets = {0, 1, (byte) 0xC3, (byte) 0xA9, (byte) 0xFF, 0x3B, 0x0A, 0x22};
        lotDeReprise(locataire, lot, octets);
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();

        // Act
        archive.ecrire(new LocataireId(locataire), sortie);

        // Assert
        assertThat(new String(TenantExporte.fichiers(sortie.toByteArray()).get("integration.fichier_lot.csv"), StandardCharsets.UTF_8))
                .isEqualTo("locataire_id,lot_id,contenu\r\n" + locataire + "," + lot + "," + Base64.getEncoder().encodeToString(octets) + "\r\n");
    }

    private static void lotDeReprise(UUID locataire, UUID lot, byte[] octets) {
        proprietaire().sql("INSERT INTO integration.lot_reprise (locataire_id, id, numero, type, activer, etat, lignes, a_appliquer, "
                + "inchangees, appliquees, rejetees, depose_par, depose_le, applications, version) "
                + "VALUES (:l, :id, 1, 'denrees', false, 'VALIDE', 1, 1, 0, 0, 0, 'essai', now(), 0, 0)")
                .param("l", locataire).param("id", lot).update();
        proprietaire().sql("INSERT INTO integration.fichier_lot (locataire_id, lot_id, contenu) VALUES (:l, :id, :octets)")
                .param("l", locataire).param("id", lot).param("octets", octets).update();
    }

    private static String sha256(byte[] contenu) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
