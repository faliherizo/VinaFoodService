package ca.vinaitsolution.vinafoodservice.commun.application.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Exception explicite à la règle « tout port de données reçoit le tenant » (ADR 0011) : un port du registre des tenants,
 * lu par la console plateforme, couvre par nature tous les tenants. Autorisée dans le seul module {@code locataire}
 * (règle ArchUnit).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RegistrePlateforme {
}
