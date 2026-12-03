package ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Exécution de la commande interceptée (ADR 0013) : une exception non vérifiée passe telle quelle, une vérifiée est enveloppée. */
class InterceptionConfigurationAdaptateurTest {

    private static ProceedingJoinPoint levant(Throwable exception) {
        return (ProceedingJoinPoint) Proxy.newProxyInstance(ProceedingJoinPoint.class.getClassLoader(),
                new Class<?>[] {ProceedingJoinPoint.class}, (proxy, methode, arguments) -> {
                    throw exception;
                });
    }

    @Test
    void doitEnvelopperUneExceptionVerifieeInattendue() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> InterceptionConfigurationAdaptateur.poursuivre(levant(new IOException("disque"))))
                .withCauseInstanceOf(IOException.class);
    }

    @Test
    void doitLaisserPasserUneErreurDuGestionnaire() {
        // Act & Assert
        assertThatExceptionOfType(StackOverflowError.class).isThrownBy(() -> InterceptionConfigurationAdaptateur.poursuivre(
                levant(new StackOverflowError())));
    }
}
