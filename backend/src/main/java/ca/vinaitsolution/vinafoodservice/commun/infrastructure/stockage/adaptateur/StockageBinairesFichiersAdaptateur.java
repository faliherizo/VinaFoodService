package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;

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
 * Binaires en fichiers sous une racine (poste et essais). Un dépôt écrit un fichier temporaire voisin puis le renomme d'un coup : une
 * lecture concurrente ne voit jamais un binaire à moitié écrit. Tout chemin résolu doit rester sous la racine.
 */
public class StockageBinairesFichiersAdaptateur implements StockageBinaires {

    private final Path racine;

    public StockageBinairesFichiersAdaptateur(Path racine) {
        this.racine = racine.toAbsolutePath().normalize();
    }

    @Override
    public void deposer(String cle, byte[] octets, String typeMedia) {
        Path chemin = chemin(cle);
        try {
            Files.createDirectories(chemin.getParent());
            ecrireDUnCoup(Files.createTempFile(chemin.getParent(), ".depot-", ".tmp"), chemin, octets);
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    /** Un échec d'écriture ou de renommage ne laisse pas le fichier temporaire derrière lui. */
    static void ecrireDUnCoup(Path temporaire, Path chemin, byte[] octets) throws IOException {
        try {
            Files.write(temporaire, octets);
            Files.move(temporaire, chemin, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException panne) {
            Files.deleteIfExists(temporaire);
            throw panne;
        }
    }

    @Override
    public Optional<byte[]> lire(String cle) {
        try {
            return Optional.of(Files.readAllBytes(chemin(cle)));
        } catch (NoSuchFileException absent) {
            return Optional.empty();
        } catch (IOException panne) {
            throw new UncheckedIOException(panne);
        }
    }

    @Override
    public void retirerPrefixe(String prefixe) {
        Path dossier = chemin(prefixe);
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
            throw new IllegalArgumentException("clé de stockage hors de la racine");
        }
        return chemin;
    }
}
