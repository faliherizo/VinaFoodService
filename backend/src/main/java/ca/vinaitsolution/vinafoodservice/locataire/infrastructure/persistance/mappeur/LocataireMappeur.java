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
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.LocataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.ProfilLocataireJpa;

import java.util.List;
import java.util.Optional;

/** Registre ⇄ agrégat ou vue ; les langues actives sont stockées « fr-CA,en-CA » (liste fermée, sans virgule interne). */
public final class LocataireMappeur {

    private static final String SEPARATEUR = ",";

    private LocataireMappeur() {
    }

    public static LocataireJpa enregistrement(Locataire locataire) {
        ProfilLocataire profil = locataire.profil();
        return new LocataireJpa(locataire.id().valeur(), new ProfilLocataireJpa(profil.code().valeur(), profil.nom().valeur(),
                String.join(SEPARATEUR, profil.langues().valeurs()), profil.fuseau().valeur()),
                locataire.administrateurInitial().valeur(), motif(locataire));
    }

    /** Motif de suspension ; nul si le tenant est actif. */
    public static String motif(Locataire locataire) {
        return locataire.suspension().map(MotifSuspension::texte).orElse(null);
    }

    public static Locataire locataire(LocataireEnregistrement ligne) {
        ProfilLocataireJpa profil = ligne.profil();
        return new Locataire(new LocataireId(ligne.id()), new ProfilLocataire(new CodeLocataire(profil.code()),
                new NomLocataire(profil.nom()), new LanguesActives(langues(profil)), new FuseauHoraire(profil.fuseauHoraire())),
                new SujetAdministrateur(ligne.administrateurInitial()),
                Optional.ofNullable(ligne.motifSuspension()).map(MotifSuspension::new));
    }

    public static LocataireVue vue(LocataireEnregistrement ligne) {
        ProfilLocataireJpa profil = ligne.profil();
        return new LocataireVue(ligne.id(), profil.code(), profil.nom(), langues(profil), profil.fuseauHoraire(),
                ligne.administrateurInitial(), Optional.ofNullable(ligne.motifSuspension()));
    }

    private static List<String> langues(ProfilLocataireJpa profil) {
        return List.of(profil.languesActives().split(SEPARATEUR));
    }
}
