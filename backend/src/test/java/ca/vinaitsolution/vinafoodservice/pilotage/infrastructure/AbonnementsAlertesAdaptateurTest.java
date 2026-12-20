package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AbonnementsAlertesContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AbonnementsAlertesAdaptateurTest extends IntegrationPostgres implements AbonnementsAlertesContrat {

    @Autowired
    private AbonnementsAlertesRepository abonnements;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public AbonnementsAlertesRepository abonnements() {
        return abonnements;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Test
    void doitIgnorerUneCibleDUnTypeQueLeLogicielNeConnaitPlus() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO pilotage.abonnement_alerte (locataire_id, id, abonne_nature, abonne, site_id, type, modifie_par, modifie_le)
                VALUES (:l, gen_random_uuid(), 'UTILISATEUR', 'chef', NULL, 'RETIRE', 'essai', now())
                """).param("l", locataire.valeur()).update();

        // Act
        AbonnementAlertes charge = abonnements.charger(locataire, Abonne.utilisateur(CHEF));

        // Assert
        assertThat(charge.estVide()).isTrue();
        assertThat(abonnements.tous(locataire)).isEmpty();
    }
}
