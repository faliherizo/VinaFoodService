package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Comptes provisionnés par SCIM (ADR 0111) ; unicités du nom d'utilisateur (sans égard à la casse) et de l'identifiant externe. */
@Repository
public class CompteProvisionneRepositoryAdaptateur implements CompteProvisionneRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public CompteProvisionneRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        try {
            jdbc.sql(ProvisionnementSql.COMPTE_AJOUTER).param("locataire", compte.locataire().valeur())
                    .param("utilisateur", compte.utilisateur().valeur()).param("nom", compte.nomUtilisateur().valeur())
                    .param("externe", compte.identifiantExterne().valeur()).update();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomUtilisateurDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        try {
            jdbc.sql(ProvisionnementSql.COMPTE_RENOMMER).param("locataire", compte.locataire().valeur())
                    .param("utilisateur", compte.utilisateur().valeur()).param("nom", compte.nomUtilisateur().valeur()).update();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomUtilisateurDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompteProvisionne> charger(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.COMPTE_CHARGER).param("locataire", locataire.valeur())
                .param("utilisateur", utilisateur.valeur())
                .query((ligne, rang) -> new CompteProvisionne(utilisateur, locataire,
                        new NomUtilisateurScim(ligne.getString("nom_utilisateur")),
                        new IdentifiantExterneScim(ligne.getString("identifiant_externe")))).optional();
    }

    @Override
    @Transactional
    public void retirer(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        jdbc.sql(ProvisionnementSql.COMPTE_RETIRER).param("locataire", compte.locataire().valeur())
                .param("utilisateur", compte.utilisateur().valeur()).update();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UtilisateurId> provisionnesParmi(LocataireId locataire, Set<UtilisateurId> utilisateurs) {
        if (utilisateurs.isEmpty()) {
            return Set.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.COMPTES_PARMI).param("locataire", locataire.valeur())
                .param("utilisateurs", utilisateurs.stream().map(UtilisateurId::valeur).toList())
                .query(UUID.class).list().stream().map(UtilisateurId::new).collect(Collectors.toUnmodifiableSet());
    }
}
