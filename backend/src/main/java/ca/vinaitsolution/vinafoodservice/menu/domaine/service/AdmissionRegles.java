package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Admission;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Admission d'un changement par les règles de composition actives (ADR 0143) : admis s'il n'ajoute aucune violation bloquante au
 * cycle tel qu'il est. La popularité prévue est celle du cycle lu (une recommandation remplace un mets par un mets du même type : la
 * part du type ne change pas).
 */
public final class AdmissionRegles implements Admission {

    private final ControleCycle controle;
    private final List<RegleAppliquee> regles;
    private final Map<RecetteId, CaracteristiquesMets> caracteristiques;
    private final PopularitesCycle popularites;
    private final long bloquantesAvant;

    /** Règles actives et caractéristiques des mets connus (cycle et candidats) ; {@code avant} : les menus du cycle lu. */
    public AdmissionRegles(ControleCycle controle, List<RegleAppliquee> regles, Map<RecetteId, CaracteristiquesMets> caracteristiques,
                           Etat avant) {
        this.controle = Objects.requireNonNull(controle, "controle");
        this.regles = List.copyOf(regles);
        this.caracteristiques = Map.copyOf(caracteristiques);
        this.popularites = avant.popularites();
        this.bloquantesAvant = bloquantes(controle.controler(this.regles, avant.menus(), this.caracteristiques, popularites));
    }

    /** Menus du cycle lu et leur popularité prévue. */
    public record Etat(MenusCycle menus, PopularitesCycle popularites) {

        public Etat {
            Objects.requireNonNull(menus, "menus");
            Objects.requireNonNull(popularites, "popularites");
        }
    }

    @Override
    public boolean admet(MenusCycle apres) {
        return regles.isEmpty() || bloquantes(controle.controler(regles, apres, caracteristiques, popularites)) <= bloquantesAvant;
    }

    /** Violations bloquantes (une règle bloquante non évaluée compte pour une). */
    public static long bloquantes(RapportControle rapport) {
        return rapport.resultats().stream().filter(ResultatRegle::estBloquant)
                .mapToLong(resultat -> Math.max(1, resultat.violations().size())).sum();
    }

    /** Nombre de règles bloquantes actives : facteur d'ensemble publié. */
    public long reglesBloquantes() {
        return regles.stream().filter(regle -> regle.severite() == Severite.BLOQUANTE).count();
    }
}
