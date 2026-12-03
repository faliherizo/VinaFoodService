package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LanguesActives;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ProfilLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.SujetAdministrateur;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL → agrégat ou vue ; les langues actives sont stockées « fr-CA,en-CA » (liste fermée, sans virgule interne). */
public final class LocataireLigneMappeur {

    public static final String SEPARATEUR = ",";

    private LocataireLigneMappeur() {
    }

    public static Locataire locataire(ResultSet ligne) throws SQLException {
        return new Locataire(new LocataireId(ligne.getObject("locataire_id", UUID.class)),
                new ProfilLocataire(new CodeLocataire(ligne.getString("code")), new NomLocataire(ligne.getString("nom")),
                        new LanguesActives(langues(ligne)), new FuseauHoraire(ligne.getString("fuseau_horaire"))),
                new SujetAdministrateur(ligne.getString("administrateur_initial")),
                Optional.ofNullable(ligne.getString("motif_suspension")).map(MotifSuspension::new));
    }

    public static LocataireVue vue(ResultSet ligne) throws SQLException {
        return new LocataireVue(ligne.getObject("locataire_id", UUID.class), ligne.getString("code"), ligne.getString("nom"),
                langues(ligne), ligne.getString("fuseau_horaire"), ligne.getString("administrateur_initial"),
                Optional.ofNullable(ligne.getString("motif_suspension")));
    }

    private static List<String> langues(ResultSet ligne) throws SQLException {
        return List.of(ligne.getString("langues_actives").split(SEPARATEUR));
    }
}
