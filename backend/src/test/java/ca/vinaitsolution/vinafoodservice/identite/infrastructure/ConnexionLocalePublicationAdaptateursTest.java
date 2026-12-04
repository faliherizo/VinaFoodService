package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CodesLocatairesContrat;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SessionsLocalesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Nested;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrats des ports publiés au module commun (code public des tenants, sessions locales) contre PostgreSQL réel et la RLS. */
class ConnexionLocalePublicationAdaptateursTest extends IntegrationPostgres {

    @Autowired
    private CodesLocataires codes;
    @Autowired
    private SessionsLocales sessions;

    @Nested
    class Registre implements CodesLocatairesContrat {

        @Override
        public CodesLocataires codes() {
            return codes;
        }

        @Override
        public LocataireId inscrire(String code, boolean estActif) {
            UUID locataire = UUID.randomUUID();
            proprietaire().sql("INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, fuseau_horaire, "
                            + "administrateur_initial, motif_suspension) VALUES (:id, :code, 'Tenant de contrat', 'fr-CA', "
                            + "'America/Toronto', 'administrateur-contrat', :motif)")
                    .param("id", locataire).param("code", code).param("motif", estActif ? null : "Suspendu pour l'essai").update();
            return new LocataireId(locataire);
        }
    }

    @Nested
    class ComptesLocaux implements SessionsLocalesContrat {

        @Override
        public SessionsLocales sessions() {
            return sessions;
        }

        @Override
        public void preparer(LocataireId locataire, Compte compte) {
            UUID utilisateur = UUID.randomUUID();
            var base = proprietaire();
            base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :u, :s, 'Contrat', :a)")
                    .param("t", locataire.valeur()).param("u", utilisateur).param("s", compte.sujet())
                    .param("a", compte.etats().estUtilisateurActif()).update();
            if ("annuaire".equals(compte.methode())) {
                base.sql("INSERT INTO identite.compte_annuaire (locataire_id, utilisateur_id, generation) VALUES (:t, :u, :g)")
                        .param("t", locataire.valeur()).param("u", utilisateur).param("g", compte.generation()).update();
                base.sql("INSERT INTO identite.parametres_annuaire (locataire_id, est_actif, url, base_recherche, attribut_identifiant, "
                        + "base_groupes, compte_service, certificat_autorite) VALUES (:t, :m, 'ldaps://annuaire.test:636', 'dc=test', 'uid', "
                        + "'dc=test', 'cn=service,dc=test', 'PEM')").param("t", locataire.valeur())
                        .param("m", compte.etats().estModeActif()).update();
                return;
            }
            base.sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, generation) VALUES (:t, :u, "
                    + "'contrat@exemple.qc.ca', :g)").param("t", locataire.valeur()).param("u", utilisateur).param("g", compte.generation()).update();
            base.sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes, "
                    + "validite_lien_minutes, longueur_minimale) VALUES (:t, :m, 5, 15, 15, 8)")
                    .param("t", locataire.valeur()).param("m", compte.etats().estModeActif()).update();
        }
    }
}
