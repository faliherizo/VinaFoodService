package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.CongelationIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.RetraitParInventaire;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Refus du registre de congélation (VF-12). */
class ExceptionsLotsTest {

    static Stream<Arguments> refus() {
        return Stream.of(
                Arguments.of(new CongelationIntrouvable(), RessourceIntrouvable.class, "inventaire.congelation.introuvable"),
                Arguments.of(new RetraitParInventaire(), ConflitMetier.class, "inventaire.congelation.retrait-par-inventaire"));
    }

    @ParameterizedTest
    @MethodSource("refus")
    void doitPorterLeCodeEtLaFamilleDeChaqueRefus(ExceptionMetier erreur, Class<?> famille, String attendu) {
        // Act
        String code = erreur.code();

        // Assert
        assertThat(erreur).isInstanceOf(famille);
        assertThat(code).isEqualTo(attendu);
    }
}
