package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.AbonnementsAlertesMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande.CibleSaisie;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Cibles saisies d'un abonnement aux alertes (VF-50) : une demande ou une liste absente vaut un désabonnement. */
class AbonnementsAlertesMappeurTest {

    @Test
    void doitTraiterUneDemandeAbsenteCommeUnDesabonnement() {
        // Act
        List<CibleSaisie> cibles = AbonnementsAlertesMappeur.cibles(null);

        // Assert
        assertThat(cibles).isEmpty();
    }

    @Test
    void doitTraiterUneListeDeCiblesAbsenteCommeUnDesabonnement() {
        // Arrange
        AbonnementAlertesDemande demande = new AbonnementAlertesDemande(null);

        // Act
        List<CibleSaisie> cibles = AbonnementsAlertesMappeur.cibles(demande);

        // Assert
        assertThat(cibles).isEmpty();
    }

    @Test
    void doitSaisirUneCibleAbsenteCommeUneCibleSansSiteNiType() {
        // Arrange
        AbonnementAlertesDemande demande = new AbonnementAlertesDemande(Collections.singletonList(null));

        // Act
        List<CibleSaisie> cibles = AbonnementsAlertesMappeur.cibles(demande);

        // Assert
        assertThat(cibles).containsExactly(new CibleSaisie(Optional.empty(), Optional.empty()));
    }
}
