package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.EffacementTenant;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.empreinte.adaptateur.EmpreinteAttestationAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesSauvegardes;
import ca.vinaitsolution.vinafoodservice.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Fonction {@code locataire.detruire_tenant} (ADR 0017) sur PostgreSQL réel : toutes les lignes du tenant suspendu détruites, ordre
 * des clés étrangères respecté, autre tenant intact (CA-3) ; tenant
 * actif et absence de portée plateforme refusés.
 */
class EffacementTenantAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private EffacementTenant effacement;

    @Autowired
    private JdbcClient applicatif;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private RecetteRepository recettes;

    @Test
    void doitDetruireToutesLesLignesDuTenantSuspenduEtEpargnerLesAutres() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        UUID epargne = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "detr-85041299");
        TenantExporte.preparer(mvc, epargne, "epar-85041299");
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(decompte).containsEntry("referentiel.catalogue", 1L).containsKey("identite.utilisateur")
                .doesNotContainKey("locataire.locataire");
        assertThat(compter("referentiel.catalogue", detruit)).isZero();
        assertThat(compter("identite.utilisateur", detruit)).isZero();
        assertThat(compter("referentiel.catalogue", epargne)).isEqualTo(1);
        assertThat(proprietaire().sql("SELECT motif_suspension FROM locataire.locataire WHERE locataire_id = :l").param("l", detruit)
                .query(String.class).single()).isEqualTo("Données détruites (MT-09 b)");
    }

    @Test
    void doitDetruireLesRecettesActivesEtRemplaceesEtLesSubstitutsDUnGabaritMalgreLeurImmuabilite() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "recd-85041299");
        recetteRemplaceePuisActive(new LocataireId(detruit));
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(decompte).containsEntry("recette.version_recette", 2L).containsKey("recette.ingredient");
        assertThat(compter("recette.ingredient", detruit)).isZero();
        assertThat(compter("recette.substitut", detruit)).isZero();
        assertThat(compter("recette.recette", detruit)).isZero();
    }

    @Test
    void doitRefuserLaDestructionDUnTenantActif() throws Exception {
        // Arrange
        UUID actif = UUID.randomUUID();
        TenantExporte.preparer(mvc, actif, "ACTI85041299");

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> effacement.effacer(new LocataireId(actif)));
    }

    @Test
    void doitRefuserLaDestructionHorsPorteePlateforme() {
        // Arrange
        UUID locataire = UUID.randomUUID();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat ->
                applicatif.sql("SELECT locataire.detruire_tenant(:l)").param("l", locataire).query().singleRow()));
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        EmpreinteAttestationAdaptateur inconnu = new EmpreinteAttestationAdaptateur("SHA-999");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.sha256("contenu"));
    }

    @Test
    void doitCalculerLEmpreinteSha256EtRetenirLaRetentionParDefaut() {
        // Act
        String empreinte = new EmpreinteAttestationAdaptateur(EmpreinteAttestationAdaptateur.SHA_256).sha256("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(new ProprietesSauvegardes(null).retention()).isEqualTo(Duration.ofDays(35));
    }

    /** Version 1 remplacée puis version 2 active : leurs lignes sont immuables pour le tenant (ADR 0113). */
    private void recetteRemplaceePuisActive(LocataireId locataire) {
        Recette nouvelle = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), "Poulet");
        recettes.ajouter(nouvelle);
        Recette active = nouvelle.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        recettes.mettreAJour(active, nouvelle.revision().version());
        Recette remplacee = active.ouvrirVersion(RecetteFabrique.modification(2))
                .modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(3))
                .activerBrouillon(RecetteFabrique.modification(4));
        recettes.mettreAJour(remplacee, active.revision().version());
    }

    private static void suspendre(UUID locataire) {
        proprietaire().sql("UPDATE locataire.locataire SET motif_suspension = 'Fin du contrat signé' WHERE locataire_id = :l")
                .param("l", locataire).update();
    }

    private static long compter(String table, UUID locataire) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", locataire).query(Long.class).single();
    }
}
