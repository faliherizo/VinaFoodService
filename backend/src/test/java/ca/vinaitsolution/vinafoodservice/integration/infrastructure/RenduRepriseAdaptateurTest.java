package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurLigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleEssai;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.export.adaptateur.RenduRepriseAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Gabarits et rapports de reprise en CSV (VF-29) : en-têtes dans la langue demandée, une ligne par erreur, codes traduits. */
class RenduRepriseAdaptateurTest {

    private static final RapportLotVue RAPPORT = new RapportLotVue(12, CibleEssai.TYPE, List.of(
            new LigneLotVue(2, "APPLIQUEE", "A", List.of()),
            new LigneLotVue(3, "REJETEE", "B", List.of(new ErreurLigneLotVue(Optional.of("nom"), "essai.nom.requis"),
                    new ErreurLigneLotVue(Optional.empty(), "integration.ligne.colonnes")))));

    private final RenduRepriseAdaptateur rendu = new RenduRepriseAdaptateur(messages());

    @Test
    void doitRendreLeGabaritFrancaisEtSonNom() {
        // Act
        FichierRepriseVue gabarit = rendu.gabarit(new CibleEssai().gabarit(), "fr-CA");

        // Assert
        assertThat(gabarit.nomFichier()).isEqualTo("gabarit-essai.csv");
        assertThat(texte(gabarit)).contains("code;nom");
    }

    @Test
    void doitRendreLeGabaritAnglais() {
        // Act
        FichierRepriseVue gabarit = rendu.gabarit(new CibleEssai().gabarit(), "en-CA");

        // Assert
        assertThat(texte(gabarit)).contains("code;name");
    }

    @Test
    void doitRendreUneLigneParErreurAvecSonMessageEtSaColonne() {
        // Act
        FichierRepriseVue fichier = rendu.rapport(RAPPORT, new CibleEssai().gabarit().colonnes(), "fr-CA");

        // Assert
        assertThat(fichier.nomFichier()).isEqualTo("rapport-L-0012.csv");
        assertThat(texte(fichier)).contains("Ligne;Statut", "2;Appliquée;A;;;", "3;Rejetée;B;nom;essai.nom.requis;Indiquez le nom",
                "3;Rejetée;B;;integration.ligne.colonnes;integration.ligne.colonnes");
    }

    @Test
    void doitNommerLesColonnesEnAnglaisDansLeRapportAnglais() {
        // Act
        FichierRepriseVue fichier = rendu.rapport(RAPPORT, new CibleEssai().gabarit().colonnes(), "en-CA");

        // Assert
        assertThat(texte(fichier)).contains(";name;essai.nom.requis;");
    }

    private static String texte(FichierRepriseVue fichier) {
        return new String(fichier.contenu(), StandardCharsets.UTF_8);
    }

    private static StaticMessageSource messages() {
        StaticMessageSource messages = new StaticMessageSource();
        Locale francais = Locale.forLanguageTag("fr-CA");
        messages.addMessage("integration.reprise.rapport.ligne", francais, "Ligne");
        messages.addMessage("integration.reprise.rapport.statut", francais, "Statut");
        messages.addMessage("integration.reprise.rapport.statut.APPLIQUEE", francais, "Appliquée");
        messages.addMessage("integration.reprise.rapport.statut.REJETEE", francais, "Rejetée");
        messages.addMessage("essai.nom.requis", francais, "Indiquez le nom");
        return messages;
    }
}
