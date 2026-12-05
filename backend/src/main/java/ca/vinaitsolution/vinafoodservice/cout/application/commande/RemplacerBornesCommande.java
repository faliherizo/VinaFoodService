package ca.vinaitsolution.vinafoodservice.cout.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.Optional;

/** Nouvelles bornes du coût par portion d'un type de plat, sur la version lue (0 : jamais borné). */
public record RemplacerBornesCommande(LocataireId locataire, TypePlatId typePlat, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Bornes saisies, absentes si non fournies. */
    public record Saisie(Optional<BigDecimal> borneBasse, Optional<BigDecimal> borneHaute) {
    }
}
