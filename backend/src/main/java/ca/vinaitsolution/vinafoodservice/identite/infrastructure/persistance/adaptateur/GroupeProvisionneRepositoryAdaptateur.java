package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Groupes provisionnés (ADR 0111) : description, membres et rôles liés. Une mise à jour n'écrit que l'écart des membres et des rôles
 * avec la base : un ajout d'un membre à un groupe de 10 000 n'écrit qu'une ligne.
 */
@Repository
public class GroupeProvisionneRepositoryAdaptateur implements GroupeProvisionneRepository {

    private static final String LOCATAIRE = "locataire";
    private static final String GROUPE = "groupe";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public GroupeProvisionneRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        try {
            jdbc.sql(ProvisionnementSql.GROUPE_AJOUTER).param(LOCATAIRE, groupe.locataire().valeur()).param("id", groupe.id().valeur())
                    .param("nom", groupe.description().nom().valeur()).param("externe", externe(groupe)).update();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomGroupeDejaUtilise::new);
        }
        ecrireComposition(groupe);
    }

    @Override
    @Transactional
    public void mettreAJour(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        try {
            jdbc.sql(ProvisionnementSql.GROUPE_DECRIRE).param(LOCATAIRE, groupe.locataire().valeur()).param("id", groupe.id().valeur())
                    .param("nom", groupe.description().nom().valeur()).param("externe", externe(groupe)).update();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomGroupeDejaUtilise::new);
        }
        ecrireComposition(groupe);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GroupeProvisionne> charger(LocataireId locataire, GroupeProvisionneId id) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.GROUPE_CHARGER).param(LOCATAIRE, locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> new GroupeProvisionne.Description(new NomGroupe(ligne.getString("nom")),
                        Optional.ofNullable(ligne.getString("identifiant_externe")).map(IdentifiantExterneScim::new)))
                .optional().map(description -> new GroupeProvisionne(id, locataire, description,
                        new GroupeProvisionne.Composition(membres(locataire, id), roles(locataire, id))));
    }

    @Override
    @Transactional
    public void retirer(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        jdbc.sql(ProvisionnementSql.GROUPE_RETIRER).param(LOCATAIRE, groupe.locataire().valeur()).param("id", groupe.id().valeur())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<RoleId> rolesDuMembre(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.ROLES_DU_MEMBRE).param(LOCATAIRE, locataire.valeur()).param("utilisateur", utilisateur.valeur())
                .query(UUID.class).list().stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    @Transactional
    public void retirerDesGroupes(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        jdbc.sql(ProvisionnementSql.MEMBRE_RETIRER_PARTOUT).param(LOCATAIRE, locataire.valeur())
                .param("utilisateur", utilisateur.valeur()).update();
    }

    private void ecrireComposition(GroupeProvisionne groupe) {
        Set<UUID> membres = groupe.membres().stream().map(UtilisateurId::valeur).collect(Collectors.toSet());
        Set<UUID> roles = groupe.roles().stream().map(RoleId::valeur).collect(Collectors.toSet());
        ecrireEcart(groupe, new Lien(ProvisionnementSql.MEMBRES, ProvisionnementSql.MEMBRE_AJOUTER, ProvisionnementSql.MEMBRE_RETIRER,
                "utilisateur"), membres);
        ecrireEcart(groupe, new Lien(ProvisionnementSql.ROLES, ProvisionnementSql.ROLE_LIER, ProvisionnementSql.ROLE_DELIER, "role"),
                roles);
    }

    /** Table de liaison d'un groupe : lecture, ajout, retrait, nom du paramètre de la cible. */
    private record Lien(String lire, String ajouter, String retirer, String cible) {
    }

    private void ecrireEcart(GroupeProvisionne groupe, Lien lien, Set<UUID> attendus) {
        Set<UUID> presents = new HashSet<>(lire(lien.lire(), groupe.locataire(), groupe.id().valeur()));
        presents.stream().filter(present -> !attendus.contains(present))
                .forEach(retire -> lier(lien.retirer(), groupe, lien.cible(), retire));
        attendus.stream().filter(attendu -> !presents.contains(attendu))
                .forEach(ajoute -> lier(lien.ajouter(), groupe, lien.cible(), ajoute));
    }

    private void lier(String sql, GroupeProvisionne groupe, String cible, UUID valeur) {
        jdbc.sql(sql).param(LOCATAIRE, groupe.locataire().valeur()).param(GROUPE, groupe.id().valeur()).param(cible, valeur).update();
    }

    private Set<UtilisateurId> membres(LocataireId locataire, GroupeProvisionneId id) {
        return lire(ProvisionnementSql.MEMBRES, locataire, id.valeur()).stream().map(UtilisateurId::new).collect(Collectors.toSet());
    }

    private Set<RoleId> roles(LocataireId locataire, GroupeProvisionneId id) {
        return lire(ProvisionnementSql.ROLES, locataire, id.valeur()).stream().map(RoleId::new).collect(Collectors.toSet());
    }

    private List<UUID> lire(String sql, LocataireId locataire, UUID groupe) {
        return jdbc.sql(sql).param(LOCATAIRE, locataire.valeur()).param(GROUPE, groupe).query(UUID.class).list();
    }

    private static String externe(GroupeProvisionne groupe) {
        return groupe.description().identifiantExterne().map(IdentifiantExterneScim::valeur).orElse(null);
    }
}
