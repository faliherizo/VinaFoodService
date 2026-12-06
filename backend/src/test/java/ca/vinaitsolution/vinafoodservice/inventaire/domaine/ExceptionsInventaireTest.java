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
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionsInventaireTest {

    @Test
    void doitPorterLeCodeEtLaFamilleDeChaqueRefus() {
        // Act & Assert
        assertCode(new SiteInventaireIntrouvable(), RessourceIntrouvable.class, "inventaire.site.introuvable");
        assertCode(new PriseIntrouvable(), RessourceIntrouvable.class, "inventaire.prise.introuvable");
        assertCode(new PriseDejaEnCours(), ConflitMetier.class, "inventaire.prise.deja-en-cours");
        assertCode(new PriseTerminee(), ConflitMetier.class, "inventaire.prise.terminee");
        assertCode(new AucunComptage(), ConflitMetier.class, "inventaire.prise.aucun-comptage");
        assertCode(new EcartsAConfirmer(), ConflitMetier.class, "inventaire.prise.ecarts-a-confirmer");
        assertCode(new InventaireOccupe(), ConflitMetier.class, "inventaire.site.occupe");
        assertCode(new ParametresHorsPortee(), AccesInterdit.class, "inventaire.parametres.hors-portee");
    }

    private static void assertCode(ExceptionMetier erreur, Class<?> famille, String code) {
        assertThat(erreur).isInstanceOf(famille);
        assertThat(erreur.code()).isEqualTo(code);
    }
}
