package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Commande de configuration journalisée (MT-05, ADR 0013) : son exécution réussie écrit une entrée du journal de configuration
 * dans la même transaction. Réservée aux commandes de configuration : jamais une commande portant un renseignement de santé.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ModificationConfiguration {

    /** Code stable « module.famille.action », p. ex. {@code referentiel.catalogue.creer}. */
    String domaine();

    /**
     * Accesseur de la commande qui désigne l'objet configuré. Vide : l'identifiant rendu par la commande, sinon les paramètres
     * uniques du tenant pour cette famille.
     */
    String objet() default "";
}
