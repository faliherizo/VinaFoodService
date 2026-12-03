package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Exception à la pagination obligatoire (normes §5, ADR 0050) : la lecture rend une vue composée de plusieurs sources dont chacune
 * est lue sous une limite explicite, et dont tout dépassement est refusé (code stable), jamais tronqué. La pagination n'a pas de
 * sens pour une vue qui ne se lit qu'entière (un axe coupé au milieu d'une période serait faux). {@link #borne()} énonce la borne
 * réelle, vérifiée par les essais.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface LectureComposeeBornee {

    /** La borne réelle de la vue, en clair (ex. « fenêtre ≤ 92 jours ; ≤ 3 000 jours administrés, ≤ 500 cultures… »). */
    String borne();
}
