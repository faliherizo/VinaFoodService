package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;

import java.util.Objects;

/** Données lues pour recommander les quantités (VF-18) : mets du menu, mets du bottin, surplus utilisables, paramètres du tenant. */
public record SourcesQuantites(MetsOfferts menus, MetsConnus mets, SurplusUtilisables surplus, ParametresQuantitesRepository parametres) {

    public SourcesQuantites {
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(surplus, "surplus");
        Objects.requireNonNull(parametres, "parametres");
    }

    /** Les paramètres du tenant, ou ceux par défaut s'il n'en a pas enregistré. */
    public ParametresQuantites parametresDe(LocataireId locataire) {
        return parametres.charger(locataire).orElseGet(() -> ParametresQuantites.parDefaut(locataire));
    }
}
