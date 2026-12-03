package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LanguesActives;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ProfilLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.SujetAdministrateur;

import java.util.List;
import java.util.UUID;

public final class LocataireFabrique {

    private LocataireFabrique() {
    }

    public static Locataire locataire(String code) {
        return Locataire.inscrire(new LocataireId(UUID.randomUUID()),
                new ProfilLocataire(new CodeLocataire(code), new NomLocataire("CISSS de l'Outaouais"),
                        new LanguesActives(List.of("fr-CA", "en-CA")), new FuseauHoraire("America/Toronto")),
                new SujetAdministrateur("admin@cisss-outaouais"));
    }

    /** Code unique au tir (le registre est partagé par tous les tests d'intégration). */
    public static String codeUnique() {
        return "c-" + UUID.randomUUID().toString().replace("-", "");
    }
}
