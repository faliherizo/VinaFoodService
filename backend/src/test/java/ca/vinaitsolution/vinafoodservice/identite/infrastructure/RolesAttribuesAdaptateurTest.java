package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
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

    @Test
    void doitListerLesRolesParNomEtLeursMembresActifsSansDoublon() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID patisserie = role(locataire, "Pâtisserie");
        UUID accueil = role(locataire, "Accueil");
        inscrire(locataire, "actif", true);
        inscrire(locataire, "double", true);
        inscrire(locataire, "desactive", false);
        attribuer(locataire, "actif", patisserie, null);
        attribuer(locataire, "double", patisserie, null);
        attribuer(locataire, "double", patisserie, UUID.randomUUID());
        attribuer(locataire, "desactive", patisserie, null);

        // Act
        Map<UUID, Set<String>> membres = roles.membres(new LocataireId(locataire), Set.of(patisserie, accueil));

        // Assert
        assertThat(membres).isEqualTo(Map.of(patisserie, Set.of("actif", "double")));
        assertThat(roles.roles(new LocataireId(locataire))).containsExactly(new RoleTenantVue(accueil, "Accueil"),
                new RoleTenantVue(patisserie, "Pâtisserie"));
        assertThat(roles.membres(new LocataireId(locataire), Set.of())).isEmpty();
        assertThat(roles.membres(new LocataireId(UUID.randomUUID()), Set.of(patisserie))).isEmpty();
        assertThat(roles.roles(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    private static UUID role(UUID locataire, String nom) {
        UUID role = UUID.randomUUID();
        proprietaire().sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (?, ?, ?, ?)")
                .params(locataire, role, "r-" + role.toString().substring(0, 8), nom).update();
        return role;
    }

    private static void inscrire(UUID locataire, String sujet, boolean actif) {
        proprietaire().sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (?, ?, ?, ?, ?)")
                .params(locataire, UUID.randomUUID(), sujet, sujet, actif).update();
    }

    private static void attribuer(UUID locataire, String sujet, UUID role, UUID installation) {
        proprietaire().sql("""
                        INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id, installation_id)
                        SELECT locataire_id, :i, id, :r, CAST(:site AS uuid) FROM identite.utilisateur WHERE locataire_id = :l AND sujet = :s""")
                .param("i", UUID.randomUUID()).param("r", role).param("site", installation).param("l", locataire).param("s", sujet).update();
    }
}
