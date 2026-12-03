package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EtatCompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteLocalJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.LienReinitialisationJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresConnexionLocaleJpa;

import java.util.Optional;

/** Entités JPA ⇄ paramètres, comptes locaux et liens de réinitialisation (ADR 0039). */
public final class ConnexionLocaleMappeur {

    private ConnexionLocaleMappeur() {
    }

    public static ParametresConnexionLocale parametres(ParametresConnexionLocaleJpa ligne) {
        return new ParametresConnexionLocale(new LocataireId(ligne.locataireId()), ligne.estActive(), ligne.essaisMaximum(),
                ligne.verrouillageMinutes(), ligne.validiteLienMinutes(), ligne.longueurMinimale());
    }

    public static CompteLocal compte(CompteLocalJpa ligne) {
        EtatCompteLocal etat = new EtatCompteLocal(Optional.ofNullable(ligne.empreinte()).map(EmpreinteMotDePasse::new), ligne.generation(),
                ligne.echecs(), Optional.ofNullable(ligne.essaiPermisLe()));
        return new CompteLocal(new LocataireId(ligne.locataireId()), new UtilisateurId(ligne.utilisateurId()),
                new CourrielCompte(ligne.courriel()), etat);
    }

    public static CompteLocalJpa enregistrement(CompteLocal compte) {
        EtatCompteLocal etat = compte.etat();
        return new CompteLocalJpa(compte.locataire().valeur(), compte.utilisateur().valeur(), compte.courriel().reveler())
                .etat(etat.empreinte().map(EmpreinteMotDePasse::valeur).orElse(null), etat.generation(), etat.echecs(),
                        etat.essaiPermisLe().orElse(null));
    }

    public static LienReinitialisation lien(LienReinitialisationJpa ligne) {
        return new LienReinitialisation(new LocataireId(ligne.locataireId()), new UtilisateurId(ligne.utilisateurId()), ligne.empreinte(),
                ligne.emisLe(), ligne.expireLe());
    }
}
