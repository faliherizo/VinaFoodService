package ca.vinaitsolution.vinafoodservice.audit.infrastructure.preuves.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ArchivePreuves;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.DossierPreuvesVue;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Dossier de preuves en ZIP (MT-09 c, règle 3) : journal de configuration (CSV de MT-05), consultations (CSV RFC 4180), attestation
 * d'isolement (JSON), puis manifeste des empreintes SHA-256 de chaque pièce.
 */
@Component
public class ArchivePreuvesZipAdaptateur implements ArchivePreuves {

    static final String ENTETE_CONSULTATIONS = "id,acteur,nature,personne_id,element_id,motif,horodatage\r\n";

    private final JsonMapper json;

    public ArchivePreuvesZipAdaptateur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public byte[] assembler(DossierPreuvesVue dossier) {
        Map<String, byte[]> pieces = new LinkedHashMap<>();
        pieces.put("journal-configuration.csv", dossier.journal().contenu());
        pieces.put("consultations-sensibles.csv", consultations(dossier.consultations()));
        pieces.put("attestation-isolement.json", json.writeValueAsBytes(dossier.isolement()));
        Map<String, Object> manifeste = new LinkedHashMap<>();
        manifeste.put("periode", Map.of("debut", dossier.debut().toString(), "fin", dossier.fin().toString()));
        manifeste.put("pieces", pieces.entrySet().stream().map(piece -> Map.of("fichier", piece.getKey(), "sha256", sha256(piece.getValue())))
                .toList());
        pieces.put("manifeste.json", json.writeValueAsBytes(manifeste));
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        ecrire(sortie, pieces);
        return sortie.toByteArray();
    }

    /** Écrit les pièces dans une archive ZIP ; une erreur d'écriture est signalée non vérifiée. */
    public static void ecrire(OutputStream sortie, Map<String, byte[]> pieces) {
        try (ZipOutputStream zip = new ZipOutputStream(sortie)) {
            for (Map.Entry<String, byte[]> piece : pieces.entrySet()) {
                zip.putNextEntry(new ZipEntry(piece.getKey()));
                zip.write(piece.getValue());
                zip.closeEntry();
            }
        } catch (IOException echec) {
            throw new UncheckedIOException(echec);
        }
    }

    static byte[] consultations(List<ConsultationVue> consultations) {
        String lignes = consultations.stream().map(c -> String.join(",", c.id().toString(), champ(c.acteur()), c.nature(),
                c.personne().toString(), c.element().toString(), champ(c.motif().orElse("")), c.horodatage().toString()) + "\r\n")
                .collect(Collectors.joining());
        return (ENTETE_CONSULTATIONS + lignes).getBytes(StandardCharsets.UTF_8);
    }

    static String champ(String valeur) {
        boolean doitCiter = valeur.chars().anyMatch(caractere -> caractere == ',' || caractere == '"' || caractere == '\n'
                || caractere == '\r');
        return doitCiter ? '"' + valeur.replace("\"", "\"\"") + '"' : valeur;
    }

    static String sha256(byte[] contenu) {
        return empreinte("SHA-256", contenu);
    }

    /** Empreinte hexadécimale selon l'algorithme désigné ; un algorithme indisponible est une erreur de configuration. */
    public static String empreinte(String algorithme, byte[] contenu) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(contenu));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
