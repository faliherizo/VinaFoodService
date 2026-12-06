package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Saisie opérationnelle tracée (EF-62, ADR 0156) : son exécution réussie écrit, dans la même transaction, une trace en ajout seul au
 * journal des saisies du module audit — nature, objet saisi, site, jour concerné, valeur, auteur et instant. Les chemins désignent
 * des champs de la commande aplatie (« saisie.siteId ») ; un chemin vide ou absent de la commande laisse le champ vide.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SaisieTracee {

    /** Code stable « module.saisie », p. ex. {@code prevision.presence-reelle}. */
    String nature();

    /** Chemins des champs qui identifient l'objet saisi : deux saisies du même objet en sont une correction. */
    String[] objet();

    /** Chemin du site de la saisie (vide : saisie sans site, lisible seulement sur tout le tenant). */
    String site() default "";

    /** Chemin du jour concerné par la saisie. */
    String jour() default "";

    /** Chemin de la valeur numérique saisie. */
    String valeur() default "";
}
