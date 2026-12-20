package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Abonnés aux alertes hors requête (VF-50, ADR 0178), sur PostgreSQL réel : rôles et membres actifs publiés par l'identité,
 * permissions résolues comme pour une requête, calcul exécuté sous ces permissions puis contexte rétabli.
 */
class AbonnesAlertesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private AbonnesAlertesPilotage abonnes;
    @Autowired
    private PorteeUtilisateur portee;

    @Test
    void doitPublierLesRolesEtLeursSeulsMembresActifs() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        Jetons.porteur(locataire, "inventaire.lire");
        Jetons.porteur(locataire, "production.lire");
        String actif = Jetons.sujet("inventaire.lire");
        String desactive = Jetons.sujet("production.lire");
        proprietaire().sql("UPDATE identite.utilisateur SET est_actif = false WHERE locataire_id = :l AND sujet = :s")
                .param("l", locataire).param("s", desactive).update();
        LocataireId tenant = new LocataireId(locataire);

        // Act
        Map<UUID, Set<String>> membres = abonnes.membres(tenant, abonnes.roles(tenant).stream().map(RoleTenantVue::id)
                .collect(Collectors.toSet()));

        // Assert
        assertThat(abonnes.roles(tenant)).hasSize(2).extracting(RoleTenantVue::nom).containsOnly("Rôle de test");
        assertThat(membres).hasSize(1).containsValue(Set.of(actif));
        assertThat(abonnes.membres(tenant, Set.of())).isEmpty();
        assertThat(abonnes.membres(new LocataireId(UUID.randomUUID()), Set.of(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitResoudreLesPermissionsDUnSujetEtCalculerSousEllesPuisRetablirLeContexte() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID site = UUID.randomUUID();
        Jetons.porteurLimite(locataire, site, "inventaire.lire");
        String sujet = proprietaire().sql("SELECT sujet FROM identite.utilisateur WHERE locataire_id = :l").param("l", locataire)
                .query(String.class).single();
        PermissionsEffectivesVue permissions = abonnes.permissions(new LocataireId(locataire), sujet);

        // Act
        Optional<Set<UUID>> sous = abonnes.sous(permissions, () -> portee.installationsAutorisees("inventaire.lire"));

        // Assert
        assertThat(sous).contains(Set.of(site));
        assertThat(abonnes.permissions(new LocataireId(locataire), "inconnu").toutesPortees()).isEmpty();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(portee.installationsAutorisees("inventaire.lire")).contains(Set.of());
    }

    @Test
    void doitRetablirLeContexteMemeSiLeCalculEchoue() {
        // Act
        Throwable echec = catchThrowable(() -> abonnes.sous(PermissionsEffectivesVue.aucune(), () -> {
            throw new IllegalStateException("panne");
        }));

        // Assert
        assertThat(echec).isInstanceOf(IllegalStateException.class);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
