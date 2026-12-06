package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.AucunComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.EcartsAConfirmer;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.InventaireOccupe;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.ParametresHorsPortee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.StockInsuffisant;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.TransfertDejaEcrit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionsInventaireTest {

    static Stream<Arguments> refus() {
        return Stream.of(
                Arguments.of(new SiteInventaireIntrouvable(), RessourceIntrouvable.class, "inventaire.site.introuvable"),
                Arguments.of(new PriseIntrouvable(), RessourceIntrouvable.class, "inventaire.prise.introuvable"),
                Arguments.of(new PriseDejaEnCours(), ConflitMetier.class, "inventaire.prise.deja-en-cours"),
                Arguments.of(new PriseTerminee(), ConflitMetier.class, "inventaire.prise.terminee"),
                Arguments.of(new AucunComptage(), ConflitMetier.class, "inventaire.prise.aucun-comptage"),
                Arguments.of(new EcartsAConfirmer(), ConflitMetier.class, "inventaire.prise.ecarts-a-confirmer"),
                Arguments.of(new InventaireOccupe(), ConflitMetier.class, "inventaire.site.occupe"),
                Arguments.of(new ParametresHorsPortee(), AccesInterdit.class, "inventaire.parametres.hors-portee"),
                Arguments.of(new StockInsuffisant(), ConflitMetier.class, "inventaire.transfert.stock-insuffisant"),
                Arguments.of(new TransfertDejaEcrit(), ConflitMetier.class, "inventaire.transfert.deja-ecrit"));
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
