package ca.vinaitsolution.vinafoodservice.recette.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

/**
 * Stockage des photographies de recette (ADR 0117) : {@code fichiers} sous un répertoire (poste, essais), ou {@code objet} dans un
 * seau S3 de la région canadienne (exploitation). Le point d'accès n'est donné que pour un stockage compatible S3 hors d'AWS. Le
 * stockage objet sans seau arrête le démarrage plutôt que d'échouer au premier dépôt.
 */
@ConfigurationProperties("vinafood.photos")
public record ProprietesPhotos(Stockage stockage, Path repertoire, Objet objet, Traitement traitement) {

    public ProprietesPhotos {
        if (stockage == Stockage.OBJET && (objet == null || objet.seau() == null || objet.seau().isBlank())) {
            throw new IllegalArgumentException("vinafood.photos.objet.seau est exigé pour le stockage objet");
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

    /**
     * Normalisations simultanées (décodage jusqu'à environ 70 Mo de trame chacune) et attente d'un permis avant le refus 503 : la
     * mémoire de l'API reste bornée quel que soit le nombre d'ajouts concurrents (OWASP API4).
     */
    public record Traitement(int simultanes, Duration attente) {

        public Traitement {
            if (simultanes < 1 || attente == null || attente.isNegative()) {
                throw new IllegalArgumentException("vinafood.photos.traitement : au moins un traitement et une attente positive");
            }
        }
    }
}
