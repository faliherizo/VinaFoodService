package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/**
 * Outils des commandes du cycle de vie d'une commande (VF-92) : horloge, identifiants, unité de travail (l'enregistrement et ce que
 * préparent les abonnés réussissent ensemble), publication des événements, et courriel du canal du fournisseur.
 */
public record ServicesCycle(Horloge horloge, GenerateurIdentifiant identifiants, UniteDeTravail unite, Diffusion diffusion) {

    /** Publication des événements et canal d'envoi des fournisseurs. */
    public record Diffusion(PublicateurEvenements publicateur, CanalFournisseurLecture canaux) {
    }

    /** Courriel du canal d'envoi du fournisseur de la commande ; vide sans canal ou sans adresse (portail seulement). */
    public Optional<String> courriel(LocataireId locataire, CommandeFournisseur commande) {
        return diffusion.canaux().canal(locataire, commande.entete().fournisseur()).orElse(CanalVue.JAMAIS_REGLE).courriel();
    }
}
