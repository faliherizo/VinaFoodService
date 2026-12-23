package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Route qui remet un fichier de données à une personne (ADR 0196) : chaque réponse réussie est consignée au journal des accès
 * (nature {@code EXPORT_DONNEES}, sujet du jeton, code de l'export), d'où la détection des exports massifs (ENF-29). Réservée aux
 * méthodes de contrôleur d'un tenant client ; ni les paramètres de la demande ni l'adresse réseau ne sont consignés.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ExportDonnees {

    /** Code stable « module.export », p. ex. {@code portabilite.export-complet} ; consigné tel quel. */
    String value();
}
