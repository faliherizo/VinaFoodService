package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Implémentation PostgreSQL d'une capacité propre au SGBD (ADR 0189), retenue par {@code vinafood.persistance.sgbd}. Un autre SGBD
 * ajoute son annotation et ses adaptateurs ; un SGBD sans adaptateur ne démarre pas (aucune portée de tenant à injecter), plutôt que
 * de tourner sans isolation.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
@ConditionalOnProperty(name = "vinafood.persistance.sgbd", havingValue = "postgresql")
public @interface DialectePostgresql {
}
