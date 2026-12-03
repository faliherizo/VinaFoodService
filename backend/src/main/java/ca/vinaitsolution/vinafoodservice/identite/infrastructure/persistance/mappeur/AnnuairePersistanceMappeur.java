package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PlageReseauVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretChiffre;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteAnnuaireJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CorrespondanceGroupeJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.DefiSecondFacteurJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JournalAccesJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresAnnuaireJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.PlageReseauInterneJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.SecondFacteurJpa;

import java.util.Optional;

/**
 * Lignes de l'annuaire, des plages internes, des comptes d'annuaire et du second facteur ↔ domaine (ADR 0045). Une ligne relue
 * repasse par les objets valeur : une valeur altérée en base (URL {@code ldap://}, plage trop large) n'est jamais utilisée.
 */
public final class AnnuairePersistanceMappeur {

    private AnnuairePersistanceMappeur() {
    }

    public static ParametresAnnuaire parametres(ParametresAnnuaireJpa ligne) {
        Revision revision = new Revision(new VersionAgregat(ligne.version()), Optional.ofNullable(ligne.modifiePar()).map(Acteur::new),
                ligne.modifieLe());
        return new ParametresAnnuaire(new LocataireId(ligne.locataireId()), ligne.estActif(), configuration(ligne), revision);
    }

    private static Optional<ParametresAnnuaire.Configuration> configuration(ParametresAnnuaireJpa ligne) {
        if (ligne.url() == null) {
            return Optional.empty();
        }
        return Optional.of(new ParametresAnnuaire.Configuration(UrlAnnuaire.lire(ligne.url()),
                new ParametresAnnuaire.Recherche(new NomDistinctif(ligne.baseRecherche()), new AttributAnnuaire(ligne.attributIdentifiant()),
                        new NomDistinctif(ligne.baseGroupes())),
                new NomDistinctif(ligne.compteService()), CertificatAutorite.lire(ligne.certificatAutorite())));
    }

    public static CorrespondanceGroupe correspondance(CorrespondanceGroupeJpa ligne) {
        return new CorrespondanceGroupe(new CorrespondanceGroupeId(ligne.id()), new LocataireId(ligne.locataireId()),
                new NomDistinctif(ligne.groupe()), new RoleId(ligne.roleId()));
    }

    public static CorrespondanceGroupeVue vue(CorrespondanceGroupeJpa ligne) {
        return new CorrespondanceGroupeVue(ligne.id(), ligne.groupe(), ligne.roleId());
    }

    /** Plage relue ; une ligne invalide (altérée) est écartée. */
    public static Optional<PlageReseauInterne> plage(PlageReseauInterneJpa ligne) {
        return PlageReseau.lireSiValable(ligne.plage()).map(plage -> new PlageReseauInterne(new PlageReseauId(ligne.id()),
                new LocataireId(ligne.locataireId()), plage, ligne.libelle()));
    }

    public static PlageReseauVue vue(PlageReseauInterneJpa ligne) {
        return new PlageReseauVue(ligne.id(), ligne.plage(), ligne.libelle());
    }

    public static CompteAnnuaire compte(CompteAnnuaireJpa ligne) {
        return new CompteAnnuaire(new LocataireId(ligne.locataireId()), new UtilisateurId(ligne.utilisateurId()),
                new CompteAnnuaire.Etat(ligne.generation(), ligne.echecsConsecutifs(), Optional.ofNullable(ligne.essaiPermisLe()),
                        Optional.ofNullable(ligne.derniereConnexionLe())));
    }

    public static CompteAnnuaireJpa ligne(CompteAnnuaire compte) {
        CompteAnnuaire.Etat etat = compte.etat();
        return new CompteAnnuaireJpa(new CompteAnnuaireJpa.Valeurs(compte.utilisateur().valeur(), compte.locataire().valeur(),
                etat.generation(), etat.echecs(), etat.essaiPermisLe().orElse(null), etat.derniereConnexionLe().orElse(null)));
    }

    public static SecondFacteur facteur(SecondFacteurJpa ligne) {
        return new SecondFacteur(new LocataireId(ligne.locataireId()), new UtilisateurId(ligne.utilisateurId()),
                new SecretChiffre(ligne.secretChiffre()), new SecondFacteur.Etat(ligne.estActif(), ligne.dernierPas(),
                ligne.echecsConsecutifs(), Optional.ofNullable(ligne.essaiPermisLe()), Optional.ofNullable(ligne.activeLe())));
    }

    public static SecondFacteurJpa ligne(SecondFacteur facteur) {
        SecondFacteur.Etat etat = facteur.etat();
        return new SecondFacteurJpa(new SecondFacteurJpa.Valeurs(facteur.utilisateur().valeur(), facteur.locataire().valeur(),
                facteur.secret().encode(), etat.estActif(), etat.dernierPas(), etat.echecs(), etat.essaiPermisLe().orElse(null),
                etat.activeLe().orElse(null)));
    }

    /** Défi relu ; une méthode inconnue (ligne altérée) le rend inutilisable. */
    public static Optional<DefiSecondFacteur> defi(DefiSecondFacteurJpa ligne) {
        return MethodeAuthentification.parCode(ligne.methode()).map(methode -> new DefiSecondFacteur(new LocataireId(ligne.locataireId()),
                ligne.empreinte(), new DefiSecondFacteur.Porteur(new UtilisateurId(ligne.utilisateurId()), methode, ligne.generation()),
                ligne.expireLe(), ligne.essais()));
    }

    public static DefiSecondFacteurJpa ligne(DefiSecondFacteur defi) {
        return new DefiSecondFacteurJpa(new DefiSecondFacteurJpa.Valeurs(defi.empreinte(), defi.locataire().valeur(),
                defi.porteur().utilisateur().valeur(), defi.porteur().methode().code(), defi.porteur().generation(), defi.expireLe(),
                defi.essais()));
    }

    public static EntreeJournalAccesVue vue(JournalAccesJpa ligne) {
        return new EntreeJournalAccesVue(ligne.horodatage(), ligne.nature(), vide(ligne.sujet()), vide(ligne.methode()),
                vide(ligne.origine()), vide(ligne.detail()));
    }

    private static String vide(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
