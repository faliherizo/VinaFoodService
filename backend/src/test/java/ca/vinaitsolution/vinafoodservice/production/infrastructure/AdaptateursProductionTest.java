package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Décisions propres aux adaptateurs PostgreSQL, hors du contrat commun à la doublure : un refus de la base qui n'est pas la
 * correction unique reste une erreur technique (jamais « déjà corrigée »), et une liste vide de mets n'interroge pas le bottin.
 */
class AdaptateursProductionTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private PerteRepository pertes;

    @Autowired
    private MetsProduction mets;

    @Test
    void doitLaisserPasserLeRefusDUnePerteDejaInscrite() {
        // Arrange
        Perte perte = ProductionFabrique.perteMets(locataire, ProductionFabrique.site(), "3");
        pertes.ajouter(perte);

        // Act & Assert
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> pertes.ajouter(perte));
    }

    @Test
    void doitLaisserPasserLeRefusDUneCorrectionQuiReprendUnIdentifiantExistant() {
        // Arrange
        Perte perte = ProductionFabrique.perteMets(locataire, ProductionFabrique.site(), "3");
        pertes.ajouter(perte);
        Perte correction = perte.corrigee(perte.id(), new Perte.Rectification(ProductionFabrique.quantite("2"),
                perte.classement().categorie(), perte.classement().cause(), new Motif("Recompte")), perte.evaluation(),
                ProductionFabrique.saisie());

        // Act & Assert
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> pertes.ajouter(correction));
    }

    @Test
    void doitRendreAucunMetsPourUneListeVide() {
        // Act
        Map<RecetteId, MetsProductionVue> trouves = mets.parIdentifiants(locataire, Set.of());

        // Assert
        assertThat(trouves).isEmpty();
    }
}
