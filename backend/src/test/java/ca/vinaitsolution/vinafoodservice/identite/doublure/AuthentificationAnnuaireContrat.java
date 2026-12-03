package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port {@link AuthentificationAnnuaire} (ADR 0045), exécuté contre la doublure ET contre OpenLDAP réel en LDAPS (LSP) :
 * mot de passe juste = la personne et ses groupes ; mot de passe faux, identifiant inconnu ou ambigu = rien ; mot de passe vide refusé
 * avant tout appel ; panne = {@link AnnuaireIndisponible}, à la liaison comme à la sonde. Chaque implémentation porte la personne
 * {@value #IDENTIFIANT} (membre de {@value #GROUPE}) et l'identifiant ambigu {@value #AMBIGU}.
 */
public interface AuthentificationAnnuaireContrat {

    String IDENTIFIANT = "jtremblay";
    String MOT_DE_PASSE = "Annuaire-Essai-2026";
    String NOM = "uid=jtremblay,ou=utilisateurs,dc=demo,dc=local";
    String GROUPE = "cn=pharmaciens,ou=groupes,dc=demo,dc=local";
    String AMBIGU = "double";

    /** Annuaire disponible. */
    AuthentificationAnnuaire annuaire();

    /** Le même annuaire, en panne (injoignable ou compte de service refusé). */
    AuthentificationAnnuaire annuaireEnPanne();

    ParametresAnnuaire.Configuration configuration();

    LocataireId locataire();

    private Optional<PersonneAnnuaireVue> authentifier(AuthentificationAnnuaire annuaire, String identifiant, String motDePasse) {
        return annuaire.authentifier(locataire(), configuration(), new SujetUtilisateur(identifiant), new MotDePasse(motDePasse));
    }

    @Test
    default void doitRendreLaPersonneEtSesGroupesPourUnMotDePasseJuste() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(annuaire(), IDENTIFIANT, MOT_DE_PASSE);

        // Assert
        assertThat(personne).get().satisfies(trouvee -> {
            assertThat(trouvee.nom().designeLeMeme(new NomDistinctif(NOM))).isTrue();
            assertThat(trouvee.groupes()).anySatisfy(groupe -> assertThat(groupe.designeLeMeme(new NomDistinctif(GROUPE))).isTrue());
        });
    }

    @Test
    default void doitNeRienRendrePourUnMotDePasseFaux() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(annuaire(), IDENTIFIANT, "Mauvais-2026");

        // Assert
        assertThat(personne).isEmpty();
    }

    @Test
    default void doitNeRienRendrePourUnMotDePasseFaitDEspaces() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(annuaire(), IDENTIFIANT, "   ");

        // Assert
        assertThat(personne).isEmpty();
    }

    /** Un mot de passe vide ferait une liaison anonyme (RFC 4513 §5.1.2) : il ne peut pas même atteindre le port. */
    @Test
    default void doitRefuserUnMotDePasseVideAvantToutAppel() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> authentifier(annuaire(), IDENTIFIANT, ""));
    }

    @Test
    default void doitNeRienRendrePourUnIdentifiantInconnu() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(annuaire(), "inconnu-du-contrat", MOT_DE_PASSE);

        // Assert
        assertThat(personne).isEmpty();
    }

    @Test
    default void doitNeRienRendrePourUnIdentifiantAmbigu() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(annuaire(), AMBIGU, MOT_DE_PASSE);

        // Assert
        assertThat(personne).isEmpty();
    }

    @Test
    default void doitSignalerLaPanneALaLiaison() {
        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> authentifier(annuaireEnPanne(), IDENTIFIANT,
                MOT_DE_PASSE));
    }

    @Test
    default void doitSignalerLaPanneALaSonde() {
        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class)
                .isThrownBy(() -> annuaireEnPanne().verifierDisponibilite(locataire(), configuration()));
    }

    @Test
    default void doitSonderSansErreurUnAnnuaireDisponible() {
        // Act
        Throwable panne = catchThrowable(() -> annuaire().verifierDisponibilite(locataire(), configuration()));

        // Assert
        assertThat(panne).isNull();
    }
}
