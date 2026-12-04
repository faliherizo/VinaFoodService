package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.DescriptionFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EffetPourcentage;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PeriodeFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresenceReelleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeFacteurId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Contingents et cédules d'essai (valeurs fictives). */
public final class PrevisionFabrique {

    public static final Acteur AUTEUR = new Acteur("chef-essai");

    private PrevisionFabrique() {
    }

    public static Contingent contingent(LocataireId locataire, String nom, int effectif) {
        return new Contingent(new ContingentId(UUID.randomUUID()), locataire, new NomContingent(nom), new Effectif(effectif));
    }

    /** Cédule « présents-absents » du contingent sur le site, à partir de la première arrivée (AAAA-MM-JJ). */
    public static Cedule cedule(Contingent contingent, SiteId site, String rotation, String premiereArrivee) {
        String[] jours = rotation.split("-");
        return new Cedule(new CeduleId(UUID.randomUUID()), contingent.locataire(), new Cedule.Affectation(contingent.id(), site),
                new Rotation(Integer.valueOf(jours[0]), Integer.valueOf(jours[1])), LocalDate.parse(premiereArrivee));
    }

    /** Facteur de la nature donnée, de {@code du} à {@code au} inclus (AAAA-MM-JJ), d'effet {@code effet} %. */
    public static FacteurPrevision facteur(LocataireId locataire, SiteId site, NatureFacteur nature, Periode periode) {
        return new FacteurPrevision(new FacteurId(UUID.randomUUID()), locataire,
                new FacteurPrevision.Portee(site, new PeriodeFacteur(LocalDate.parse(periode.du()), LocalDate.parse(periode.au()))),
                new FacteurPrevision.Nature(nature, new TypeFacteurId(UUID.randomUUID())), new EffetPourcentage(periode.effet()),
                new DescriptionFacteur("Facteur d'essai"));
    }

    /** Période (AAAA-MM-JJ, inclus) et effet en pourcentage d'un facteur d'essai. */
    public record Periode(String du, String au, int effet) {
    }

    /** Présence réelle d'un repas, saisie par l'auteur d'essai. */
    public static PresenceReelle presence(LocataireId locataire, PresenceReelle.Repas repas, int nombre) {
        return new PresenceReelle(new PresenceReelleId(UUID.randomUUID()), locataire, repas, new NombrePresences(nombre),
                new PresenceReelle.Saisie(AUTEUR, Instant.parse("2026-11-10T15:00:00Z")));
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }
}
