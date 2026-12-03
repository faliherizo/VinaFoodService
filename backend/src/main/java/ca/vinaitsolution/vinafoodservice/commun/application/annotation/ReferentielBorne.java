package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Exception à la pagination obligatoire : la lecture rend un référentiel borné par construction à {@link #MAXIMUM} éléments
 * (normes §5). L'adaptateur applique la borne dans sa requête.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ReferentielBorne {

    int MAXIMUM = 200;
}
