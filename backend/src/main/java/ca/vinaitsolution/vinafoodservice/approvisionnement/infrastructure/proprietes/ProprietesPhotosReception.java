package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Stockage des photos de non-conformité des réceptions (VF-91, ADR 0203) : {@code fichiers} sous un répertoire (poste, essais), ou
 * {@code objet} dans un seau S3 de la région canadienne (exploitation). Le stockage objet sans seau arrête le démarrage plutôt que
 * d'échouer au premier dépôt.
 */
@ConfigurationProperties("vinafood.photos-reception")
public record ProprietesPhotosReception(Stockage stockage, Path repertoire, Objet objet) {

    public ProprietesPhotosReception {
        if (stockage == Stockage.OBJET && (objet == null || objet.seau() == null || objet.seau().isBlank())) {
            throw new IllegalArgumentException("vinafood.photos-reception.objet.seau est exigé pour le stockage objet");
        }
    }

    /** Adaptateur retenu. */
    public enum Stockage { FICHIERS, OBJET }

    /** Seau, région et point d'accès facultatif du stockage objet (vide : le point d'accès d'AWS pour la région). */
    public record Objet(String seau, String region, String pointAcces) {

        public Optional<URI> pointAccesDeclare() {
            return Optional.ofNullable(pointAcces).filter(adresse -> !adresse.isBlank()).map(URI::create);
        }
    }
}
