package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.CanalRepondantRefuse;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** VF-46 (ADR 0174) : qui répond aux demandes émises, et par quel canal. */
class ReponseDemandesTest {

    @Test
    void doitDeduireLePortailDuPerimetreDuFournisseur() {
        // Arrange
        PerimetreControle fournisseur = new PerimetreControle.DuFournisseur(new FournisseurId(UUID.randomUUID()));

        // Act
        CanalRepondant canal = CanalRepondant.de(fournisseur);

        // Assert
        assertThat(canal).isEqualTo(CanalRepondant.PORTAIL_FOURNISSEUR);
    }

    @Test
    void doitConsignerHorsDuPerimetreDuFournisseur() {
        // Arrange
        PerimetreControle sites = new PerimetreControle.DesSites(Set.of(new SiteId(UUID.randomUUID())));

        // Act
        List<CanalRepondant> canaux = List.of(CanalRepondant.de(sites), CanalRepondant.de(new PerimetreControle.ToutLeTenant()));

        // Assert
        assertThat(canaux).containsOnly(CanalRepondant.CONSIGNEE);
    }

    @ParameterizedTest
    @CsvSource({"ACHETEUR, CONSIGNEE", "FOURNISSEUR, PORTAIL_FOURNISSEUR", "LES_DEUX, CONSIGNEE", "LES_DEUX, PORTAIL_FOURNISSEUR"})
    void doitAdmettreLesCanauxDuParametre(ReponseDemandes parametre, CanalRepondant canal) {
        // Act
        Throwable refus = catchThrowable(() -> parametre.exigerPermis(canal));

        // Assert
        assertThat(refus).isNull();
    }

    @ParameterizedTest
    @CsvSource({"ACHETEUR, PORTAIL_FOURNISSEUR", "FOURNISSEUR, CONSIGNEE"})
    void doitRefuserLesCanauxHorsDuParametre(ReponseDemandes parametre, CanalRepondant canal) {
        // Act & Assert
        assertThatExceptionOfType(CanalRepondantRefuse.class).isThrownBy(() -> parametre.exigerPermis(canal))
                .isInstanceOf(AccesInterdit.class).extracting(AccesInterdit::code).isEqualTo("finance.demande.canal-refuse");
    }

    @ParameterizedTest
    @CsvSource({"FOURNISSEUR, FOURNISSEUR", "ACHETEUR, ACHETEUR", "LES_DEUX, LES_DEUX"})
    void doitLireLaSaisie(String saisie, ReponseDemandes attendu) {
        // Act
        ReponseDemandes lu = ReponseDemandes.de(Optional.of(saisie));

        // Assert
        assertThat(lu).isEqualTo(attendu);
    }

    @Test
    void doitRetenirLesDeuxParDefaut() {
        // Act
        ReponseDemandes lu = ReponseDemandes.de(Optional.empty());

        // Assert
        assertThat(lu).isEqualTo(ReponseDemandes.LES_DEUX).isEqualTo(ReponseDemandes.PAR_DEFAUT);
    }

    @Test
    void doitRefuserUneValeurInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ReponseDemandes.de(Optional.of("acheteur")))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("reponseDemandes", ReponseDemandes.INVALIDE));
    }
}
