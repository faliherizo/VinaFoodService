package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CodeSecoursJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.MembreGroupeProvisionneJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.RoleGroupeProvisionneJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Clés des tables de liaison et des codes de secours (VF-67), confrontées au schéma réel : l'application n'écrit et ne lit ces tables
 * que par requête, aucune autre suite ne verrait une colonne de clé mal désignée. La base cache la ligne à un autre tenant.
 */
class ClesLiaisonsIdentitePostgresTest extends IntegrationPostgres {

    private static final String CODE = "f".repeat(64);

    private final UUID locataire = UUID.randomUUID();
    private final UUID personne = UUID.randomUUID();
    private final UUID groupe = UUID.randomUUID();
    private final UUID role = UUID.randomUUID();

    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private TransactionTemplate transaction;

    @BeforeEach
    void ecrireLesLignes() {
        inserer("utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (?, ?, 'cle', 'Clé', true)", locataire, personne);
        inserer("role (locataire_id, id, code, nom) VALUES (?, ?, 'cle', 'Clé')", locataire, role);
        inserer("compte_provisionne (locataire_id, utilisateur_id, nom_utilisateur, identifiant_externe) VALUES (?, ?, 'cle', 'cle')",
                locataire, personne);
        inserer("groupe_provisionne (locataire_id, id, nom) VALUES (?, ?, 'Clé')", locataire, groupe);
        inserer("membre_groupe_provisionne (locataire_id, groupe_id, utilisateur_id) VALUES (?, ?, ?)", locataire, groupe, personne);
        inserer("role_groupe_provisionne (locataire_id, groupe_id, role_id) VALUES (?, ?, ?)", locataire, groupe, role);
        inserer("second_facteur (locataire_id, utilisateur_id, secret_chiffre) VALUES (?, ?, 'chiffre')", locataire, personne);
        inserer("code_secours (locataire_id, empreinte, utilisateur_id) VALUES (?, ?, ?)", locataire, CODE, personne);
    }

    @Test
    void doitTrouverUnMembreParSaCleDansSonTenantSeulement() {
        // Act
        boolean trouve = existe(locataire, MembreGroupeProvisionneJpa.class, new MembreGroupeProvisionneJpa.Cle(locataire, groupe, personne));

        // Assert
        assertThat(trouve).isTrue();
        assertThat(existe(UUID.randomUUID(), MembreGroupeProvisionneJpa.class,
                new MembreGroupeProvisionneJpa.Cle(locataire, groupe, personne))).isFalse();
    }

    @Test
    void doitTrouverUnRoleLieParSaCleDansSonTenantSeulement() {
        // Act
        boolean trouve = existe(locataire, RoleGroupeProvisionneJpa.class, new RoleGroupeProvisionneJpa.Cle(locataire, groupe, role));

        // Assert
        assertThat(trouve).isTrue();
        assertThat(existe(UUID.randomUUID(), RoleGroupeProvisionneJpa.class,
                new RoleGroupeProvisionneJpa.Cle(locataire, groupe, role))).isFalse();
    }

    @Test
    void doitTrouverUnCodeDeSecoursParSaCleDansSonTenantSeulement() {
        // Act
        boolean trouve = existe(locataire, CodeSecoursJpa.class, new CodeSecoursJpa.Cle(locataire, CODE));

        // Assert
        assertThat(trouve).isTrue();
        assertThat(existe(UUID.randomUUID(), CodeSecoursJpa.class, new CodeSecoursJpa.Cle(locataire, CODE))).isFalse();
    }

    /** Cherche la clé dans la portée de ce tenant : pour un autre, c'est la base qui cache la ligne. */
    private boolean existe(UUID tenant, Class<?> type, Object cle) {
        return transaction.execute(statut -> {
            portee.appliquer(new LocataireId(tenant));
            return entites.find(type, cle) != null;
        });
    }

    private static void inserer(String ligne, Object... valeurs) {
        proprietaire().sql("INSERT INTO identite." + ligne).params(valeurs).update();
    }
}
