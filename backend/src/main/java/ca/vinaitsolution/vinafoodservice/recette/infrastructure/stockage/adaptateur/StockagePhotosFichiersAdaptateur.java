package ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.CleStockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Photographies en fichiers sous une racine (poste et essais, ADR 0117). Un dépôt écrit un fichier temporaire voisin puis le
 * renomme d'un coup : une lecture concurrente ne voit jamais un binaire à moitié écrit. Tout chemin résolu doit rester sous la
 * racine.
 */
public class StockagePhotosFichiersAdaptateur implements StockagePhotos {

    private final Path racine;

    public StockagePhotosFichiersAdaptateur(Path racine) {
        this.racine = racine.toAbsolutePath().normalize();
    }

    @Override
    public void deposer(LocataireId locataire, ReferencePhoto photo, ImageNormalisee image) {
        Path chemin = chemin(CleStockage.de(locataire, photo));
        try {
            Files.createDirectories(chemin.getParent());
            ecrireDUnCoup(Files.createTempFile(chemin.getParent(), ".depot-", ".tmp"), chemin, image.octets());
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    /** Un échec d'écriture ou de renommage ne laisse pas le fichier temporaire derrière lui. */
    private static void ecrireDUnCoup(Path temporaire, Path chemin, byte[] octets) throws IOException {
        try {
            Files.write(temporaire, octets);
            Files.move(temporaire, chemin, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException panne) {
            Files.deleteIfExists(temporaire);
            throw panne;
        }
    }

    @Override
    public Optional<byte[]> lire(LocataireId locataire, ReferencePhoto photo) {
        try {
            return Optional.of(Files.readAllBytes(chemin(CleStockage.de(locataire, photo))));
        } catch (NoSuchFileException absent) {
            return Optional.empty();
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    @Override
    public void retirer(LocataireId locataire, ReferencePhoto photo) {
        try {
            Files.deleteIfExists(chemin(CleStockage.de(locataire, photo)));
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    @Override
    public void retirerTout(LocataireId locataire) {
        Path dossier = chemin(CleStockage.prefixe(locataire));
        if (!Files.exists(dossier)) {
            return;
        }
        try (Stream<Path> contenu = Files.walk(dossier)) {
            for (Path element : contenu.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(element);
            }
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    /** @throws IllegalArgumentException si la clé sortait de la racine (elle n'est faite que d'identifiants : défense en profondeur) */
    Path chemin(String cle) {
        Path chemin = racine.resolve(cle).normalize();
        if (!chemin.startsWith(racine) || chemin.equals(racine)) {
            throw new IllegalArgumentException("clé de stockage hors de la racine des photographies");
        }
        return chemin;
    }
}
