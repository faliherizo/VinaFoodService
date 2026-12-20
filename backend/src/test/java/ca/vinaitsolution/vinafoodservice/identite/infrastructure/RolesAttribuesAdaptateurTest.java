package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Rôles attribués à une personne (VF-52), sur PostgreSQL réel : compte actif seulement, dans son tenant seulement. */
class RolesAttribuesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private RolesAttribues roles;

    @Test
    void doitRendreLesRolesDUnCompteActifDeSonTenantSeulement() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        Jetons.porteur(locataire, "menu.lire");
        Jetons.porteur(locataire, "production.lire");
        Acteur actif = new Acteur(Jetons.sujet("menu.lire"));
        Acteur desactive = new Acteur(Jetons.sujet("production.lire"));
        proprietaire().sql("UPDATE identite.utilisateur SET est_actif = false WHERE locataire_id = :l AND sujet = :s")
                .param("l", locataire).param("s", desactive.sujet()).update();
        UUID role = proprietaire().sql("""
                        SELECT a.role_id FROM identite.attribution a JOIN identite.utilisateur u
                        ON u.locataire_id = a.locataire_id AND u.id = a.utilisateur_id WHERE a.locataire_id = :l AND u.sujet = :s""")
                .param("l", locataire).param("s", actif.sujet()).query(UUID.class).single();

        // Act
        Set<UUID> attribues = roles.rolesDe(new LocataireId(locataire), actif);

        // Assert
        assertThat(attribues).containsExactly(role);
        assertThat(roles.rolesDe(new LocataireId(locataire), desactive)).isEmpty();
        assertThat(roles.rolesDe(new LocataireId(UUID.randomUUID()), actif)).isEmpty();
        assertThat(roles.rolesDe(new LocataireId(locataire), new Acteur("inconnu"))).isEmpty();
    }
}
