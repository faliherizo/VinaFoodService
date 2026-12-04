package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Cycles de menus d'essai (valeurs fictives). */
public final class MenuFabrique {

    private MenuFabrique() {
    }

    /** Cycle en brouillon du site, de cette durée, à partir de ce premier jour (AAAA-MM-JJ). */
    public static CycleMenus brouillon(LocataireId locataire, SiteId site, int duree, String debut) {
        return CycleMenus.brouillon(new CycleId(UUID.randomUUID()), locataire, planification(site, duree, debut));
    }

    /** Cycle dans cet état, avec ces journées d'exception. */
    public static CycleMenus cycle(LocataireId locataire, EtatCycle etat, Map<Integer, JourneeThematiqueId> exceptions) {
        return new CycleMenus(new CycleId(UUID.randomUUID()), locataire, planification(site(), 14, "2026-11-02"),
                new CycleMenus.Contenu(etat, exceptions));
    }

    public static CycleMenus.Planification planification(SiteId site, int duree, String debut) {
        return new CycleMenus.Planification(site, new NomCycle("Cycle d'hiver"), new DureeCycle(duree), LocalDate.parse(debut));
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }

    public static JourneeThematiqueId journee() {
        return new JourneeThematiqueId(UUID.randomUUID());
    }
}
