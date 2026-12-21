package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ValiderLotCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.LectureLot;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleEssai;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Lecture d'un lot selon son gabarit et vues publiées aux modules cibles (VF-29). */
class RepriseVuesTest {

    private final GabaritRepriseVue gabarit = new CibleEssai().gabarit();

    @Test
    void doitLireLesValeursParNomDeColonneFrancaisQuelQueSoitLEnTete() {
        // Arrange
        byte[] fichier = "Code;Name\nA;Alpha\nB;=1+1\n".getBytes(StandardCharsets.UTF_8);

        // Act
        List<LigneRepriseVue> lignes = LectureLot.lignes(fichier, gabarit);

        // Assert
        assertThat(lignes.getFirst()).isEqualTo(new LigneRepriseVue(2, Map.of("code", "A", "nom", "Alpha")));
        assertThat(lignes.get(1).erreursLecture()).containsExactly(ErreurRepriseVue.surLaColonne("nom", "integration.ligne.formule"));
    }

    @Test
    void doitTraduireLesVerdictsDeLaCibleEnVerdictsDuLot() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(new LigneRepriseVue(2, Map.of()), new LigneRepriseVue(3, Map.of()));

        // Act
        List<VerdictLigne> verdicts = LectureLot.verdicts(lignes, List.of(VerdictRepriseVue.inchangee(2, "A"),
                VerdictRepriseVue.rejetee(3, "B", List.of(ErreurRepriseVue.surLaLigne("x")))));

        // Assert
        assertThat(verdicts).containsExactly(new VerdictLigne(2, StatutLigneReprise.INCHANGEE, "A", List.of()),
                new VerdictLigne(3, StatutLigneReprise.REJETEE, "B", List.of(new ErreurLecture(Optional.empty(), "x"))));
    }

    @Test
    void doitRefuserUneCibleQuiNeRendPasUnVerdictParLigne() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(new LigneRepriseVue(2, Map.of()), new LigneRepriseVue(3, Map.of()));
        List<VerdictRepriseVue> rendus = List.of(VerdictRepriseVue.aAppliquer(2, "A"));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> LectureLot.verdicts(lignes, rendus));
    }

    @Test
    void doitRapporterSurSaColonneChaqueRefusDUneValeur() {
        // Arrange
        List<ErreurRepriseVue> erreurs = new ArrayList<>();

        // Act
        Optional<String> lue = ErreurRepriseVue.lire(erreurs, "nom", () -> {
            throw ValidationEchouee.surLeChamp("valeur", "essai.nom.invalide");
        });

        // Assert
        assertThat(lue).isEmpty();
        assertThat(erreurs).containsExactly(ErreurRepriseVue.surLaColonne("nom", "essai.nom.invalide"));
    }

    @Test
    void doitRendreLaValeurLueSansErreur() {
        // Arrange
        List<ErreurRepriseVue> erreurs = new ArrayList<>();

        // Act
        Optional<String> lue = ErreurRepriseVue.lire(erreurs, "nom", () -> "Alpha");

        // Assert
        assertThat(lue).contains("Alpha");
        assertThat(erreurs).isEmpty();
    }

    @Test
    void doitRendreUneValeurVidePourUneColonneAbsente() {
        // Act
        String valeur = new LigneRepriseVue(2, Map.of()).valeur("nom");

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRefuserUnGabaritSansColonne() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new GabaritRepriseVue("vide", 1, List.of(), "code"));
    }

    @Test
    void doitAdmettreLEnTeteFrancaisPuisAnglaisEnMinuscules() {
        // Arrange
        GabaritRepriseVue mixte = new GabaritRepriseVue("t", 1, List.of(new ColonneRepriseVue("Code_Produit", "Product_Code", true)), "c");

        // Act
        List<List<String>> entetes = mixte.entetes();

        // Assert
        assertThat(entetes).containsExactly(List.of("code_produit"), List.of("product_code"));
    }

    @Test
    void doitComparerDeuxDepotsEtDeuxFichiersParLeursOctets() {
        // Arrange
        byte[] octets = {1, 2};
        ValiderLotCommande.Depot depot = new ValiderLotCommande.Depot(Optional.of("prix"), true, Optional.empty(), octets);
        FichierRepriseVue fichier = new FichierRepriseVue("a.csv", "text/csv", octets);

        // Act
        octets[0] = 9;

        // Assert
        assertThat(depot).isEqualTo(new ValiderLotCommande.Depot(Optional.of("prix"), true, Optional.empty(), new byte[] {1, 2})).hasSameHashCodeAs(
                new ValiderLotCommande.Depot(Optional.of("prix"), true, Optional.empty(), new byte[] {1, 2}))
                .isNotEqualTo(new ValiderLotCommande.Depot(Optional.of("prix"), false, Optional.empty(), new byte[] {1, 2}))
                .isNotEqualTo(new ValiderLotCommande.Depot(Optional.empty(), true, Optional.empty(), new byte[] {1, 2}))
                .isNotEqualTo(new ValiderLotCommande.Depot(Optional.of("prix"), true, Optional.empty(), new byte[] {1}))
                .isNotEqualTo(new ValiderLotCommande.Depot(Optional.of("prix"), true, Optional.of(LocalDate.EPOCH), new byte[] {1, 2}))
                .isNotEqualTo("autre");
        assertThat(depot.fichier()).containsExactly(1, 2);
        assertThat(depot.toString()).isEqualTo("Depot[Optional[prix], 2 octets]");
        assertThat(fichier).isEqualTo(new FichierRepriseVue("a.csv", "text/csv", new byte[] {1, 2}))
                .hasSameHashCodeAs(new FichierRepriseVue("a.csv", "text/csv", new byte[] {1, 2}))
                .isNotEqualTo(new FichierRepriseVue("b.csv", "text/csv", new byte[] {1, 2}))
                .isNotEqualTo(new FichierRepriseVue("a.csv", "text/plain", new byte[] {1, 2}))
                .isNotEqualTo(new FichierRepriseVue("a.csv", "text/csv", new byte[] {2})).isNotEqualTo("autre");
        assertThat(fichier.contenu()).containsExactly(1, 2);
        assertThat(fichier.toString()).isEqualTo("FichierRepriseVue[a.csv, 2 octets]");
    }
}
