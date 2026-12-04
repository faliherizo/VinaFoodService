package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.UUID;

/** Contingents et cédules d'essai (valeurs fictives). */
public final class PrevisionFabrique {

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

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }
}
