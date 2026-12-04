package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ressources SCIM du tenant (ADR 0111) : comptes provisionnés joints à leur utilisateur, groupes et leurs membres. Filtre d'égalité
 * sans égard à la casse sur {@code userName} et {@code displayName}, exact sur {@code externalId} ; au plus 100 ressources par appel.
 */
@Component
public class ProvisionnementLectureAdaptateur implements ProvisionnementLecture {

    private static final RowMapper<UtilisateurProvisionneVue> UTILISATEUR = (ligne, rang) -> new UtilisateurProvisionneVue(
            ligne.getObject("utilisateur_id", UUID.class), ligne.getString("nom_utilisateur"), ligne.getString("nom_affiche"),
            ligne.getString("identifiant_externe"), ligne.getBoolean("est_actif"));

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ProvisionnementLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UtilisateurProvisionneVue> utilisateur(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.UTILISATEUR).param("locataire", locataire.valeur()).param("utilisateur", utilisateur.valeur())
                .query(UTILISATEUR).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UtilisateurProvisionneVue> utilisateurs(LocataireId locataire, CriteresScim criteres) {
        portee.appliquer(locataire);
        Filtre filtre = Filtre.de(criteres, NomUtilisateurScim.CHAMP);
        List<UtilisateurProvisionneVue> elements = filtre.parametrer(jdbc.sql(ProvisionnementSql.UTILISATEURS_PAGE), locataire)
                .param("limite", criteres.nombre()).param("decalage", criteres.decalage()).query(UTILISATEUR).list();
        long total = filtre.parametrer(jdbc.sql(ProvisionnementSql.UTILISATEURS_TOTAL), locataire).query(Long.class).single();
        return new Page<>(elements, criteres.debut(), criteres.nombre(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GroupeProvisionneVue> groupe(LocataireId locataire, GroupeProvisionneId groupe) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.GROUPE_CHARGER).param("locataire", locataire.valeur()).param("id", groupe.valeur())
                .query((ligne, rang) -> new GroupeProvisionneVue(groupe.valeur(), ligne.getString("nom"),
                        Optional.ofNullable(ligne.getString("identifiant_externe")), membres(locataire, groupe.valeur())))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroupeProvisionneVue> groupes(LocataireId locataire, CriteresScim criteres) {
        portee.appliquer(locataire);
        Filtre filtre = Filtre.de(criteres, NomGroupe.CHAMP);
        List<GroupeProvisionneVue> elements = filtre.parametrer(jdbc.sql(ProvisionnementSql.GROUPES_PAGE), locataire)
                .param("limite", criteres.nombre()).param("decalage", criteres.decalage())
                .query((ligne, rang) -> new GroupeProvisionneVue(ligne.getObject("id", UUID.class), ligne.getString("nom"),
                        Optional.ofNullable(ligne.getString("identifiant_externe")),
                        membres(locataire, ligne.getObject("id", UUID.class)))).list();
        long total = filtre.parametrer(jdbc.sql(ProvisionnementSql.GROUPES_TOTAL), locataire).query(Long.class).single();
        return new Page<>(elements, criteres.debut(), criteres.nombre(), total);
    }

    private List<UUID> membres(LocataireId locataire, UUID groupe) {
        return jdbc.sql(ProvisionnementSql.MEMBRES).param("locataire", locataire.valeur()).param("groupe", groupe)
                .query(UUID.class).list();
    }

    /** Valeurs du filtre d'égalité : nom (attribut propre à la ressource) ou identifiant externe ; nulles sans filtre. */
    private record Filtre(String nom, String externe) {

        static Filtre de(CriteresScim criteres, String attributNom) {
            String nom = criteres.filtre().filter(egalite -> egalite.attribut().equals(attributNom))
                    .map(CriteresScim.Egalite::valeur).orElse(null);
            String externe = criteres.filtre().filter(egalite -> egalite.attribut().equals(IdentifiantExterneScim.CHAMP))
                    .map(CriteresScim.Egalite::valeur).orElse(null);
            return new Filtre(nom, externe);
        }

        JdbcClient.StatementSpec parametrer(JdbcClient.StatementSpec requete, LocataireId locataire) {
            return requete.param("locataire", locataire.valeur()).param("nom", nom).param("externe", externe);
        }
    }
}
