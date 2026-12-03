package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Fichier de l'archive en cours d'écriture : lignes CSV comptées, empreinte SHA-256 calculée au fil de l'eau. */
public final class EntreeEmpreinte {

    private final ZipOutputStream zip;
    private final MessageDigest empreinte;
    private long lignes;
    private boolean estEntame;

    public EntreeEmpreinte(ZipOutputStream zip, String fichier) {
        this.zip = zip;
        try {
            this.empreinte = MessageDigest.getInstance("SHA-256");
            zip.putNextEntry(new ZipEntry(fichier));
        } catch (NoSuchAlgorithmException | IOException echec) {
            throw new IllegalStateException("entrée d'archive impossible", echec);
        }
    }

    public void entete(List<String> colonnes) {
        ecrire(Csv.ligne(colonnes));
        estEntame = true;
    }

    /** Vrai dès que l'en-tête est écrit. */
    public boolean estEntame() {
        return estEntame;
    }

    public void ligne(List<String> valeurs) {
        ecrire(Csv.ligne(valeurs));
        lignes++;
    }

    /** Ferme l'entrée et rend son bilan. */
    public Bilan fermer(String table) {
        try {
            zip.closeEntry();
        } catch (IOException echec) {
            throw new UncheckedIOException(echec);
        }
        return new Bilan(table, lignes, HexFormat.of().formatHex(empreinte.digest()));
    }

    private void ecrire(String texte) {
        byte[] octets = texte.getBytes(StandardCharsets.UTF_8);
        empreinte.update(octets);
        try {
            zip.write(octets);
        } catch (IOException echec) {
            throw new UncheckedIOException(echec);
        }
    }

    /** Table, nombre de lignes de données, empreinte SHA-256 hexadécimale du fichier. */
    public record Bilan(String table, long lignes, String sha256) {
    }

    /** Termine l'archive sans fermer le flux sous-jacent (réponse HTTP). */
    public static void terminer(ZipOutputStream zip) {
        try {
            zip.finish();
        } catch (IOException echec) {
            throw new UncheckedIOException(echec);
        }
    }

    /** Écrit un fichier brut (manifeste) sans empreinte. */
    public static void brut(ZipOutputStream zip, String fichier, byte[] contenu) {
        try {
            zip.putNextEntry(new ZipEntry(fichier));
            zip.write(contenu);
            zip.closeEntry();
        } catch (IOException echec) {
            throw new UncheckedIOException(echec);
        }
    }

}
