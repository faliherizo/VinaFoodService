package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;
import ca.vinaitsolution.vinafoodservice.support.CertificatsEssai;

import java.time.Instant;

/** Objets d'essai de l'annuaire (ADR 0045) : une AC d'essai partagée (générer une clé RSA coûte). */
public final class AnnuaireFabrique {

    public static final CertificatsEssai.Identite AUTORITE = CertificatsEssai.autorite("AC essai VinaFoodService");
    public static final String BASE = "ou=utilisateurs,dc=demo,dc=local";
    public static final String GROUPES = "ou=groupes,dc=demo,dc=local";
    public static final String SERVICE = "cn=admin,dc=demo,dc=local";

    private AnnuaireFabrique() {
    }

    /** Configuration vers cet hôte et ce port, approuvée par l'AC d'essai. */
    public static ParametresAnnuaire.Configuration configuration(String hote, int port) {
        return new ParametresAnnuaire.Configuration(UrlAnnuaire.lire("ldaps://" + hote + ":" + port),
                new ParametresAnnuaire.Recherche(new NomDistinctif(BASE), new AttributAnnuaire("uid"), new NomDistinctif(GROUPES)),
                new NomDistinctif(SERVICE), CertificatAutorite.lire(AUTORITE.certificatPem()));
    }

    /** Annuaire actif du tenant, enregistré une première fois (version 1). */
    public static ParametresAnnuaire actif(LocataireId locataire) {
        ParametresAnnuaire parametres = ParametresAnnuaire.initiaux(locataire);
        parametres.configurer(configuration("annuaire.exemple.local", 636), true,
                new Modification(VersionAgregat.INITIALE, new Acteur("admin-acces"), Instant.parse("2026-11-27T15:00:00Z")));
        return parametres;
    }
}
