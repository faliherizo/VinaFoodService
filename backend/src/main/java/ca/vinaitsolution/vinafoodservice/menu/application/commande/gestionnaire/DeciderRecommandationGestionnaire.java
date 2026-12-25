package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderRecommandationCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Recommandeur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionRecommandationId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Décision sur une proposition (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104, 0143), sur la version lue du cycle : la proposition est
 * recalculée et doit être encore proposée (sinon 409, périmée). Acceptée et non datée, elle remplace les choix du repas par la
 * commande existante du cycle (brouillon ou retourné seulement, tracée, EF-27) et le mets proposé devient « recommandé » : s'en écarter
 * ensuite exige un motif (VF-90) ; un réemploi daté ou un refus n'écrit que la décision.
 * Le cycle et la décision s'enregistrent ensemble.
 */
public class DeciderRecommandationGestionnaire {

    public static final String DECISION_INVALIDE = "menu.recommandation.decision-invalide";

    private final AccesCycle acces;
    private final Recommandeur recommandeur;
    private final Services services;

    /** Décisions, unité de travail, identifiants et horloge. */
    public record Services(DecisionRecommandationRepository decisions, UniteDeTravailMenu unite, GenerateurIdentifiant generateur,
                           Horloge horloge) {

        public Services {
            Objects.requireNonNull(decisions, "decisions");
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(generateur, "generateur");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    public DeciderRecommandationGestionnaire(AccesCycle acces, Recommandeur recommandeur, Services services) {
        this.acces = acces;
        this.recommandeur = recommandeur;
        this.services = services;
    }

    public DecisionEnregistreeVue traiter(DeciderRecommandationCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        DecisionRecommandation.Verdict verdict = new DecisionRecommandation.Verdict(decision(commande.choix().decision()),
                Motif.facultatif(commande.motif()), new Acte(commande.auteur(), maintenant));
        Recommandeur.Demande demande = new Recommandeur.Demande(new CodeRecommandation(commande.choix().strategie()),
                new RecommanderRequete.Periode(commande.choix().date(), commande.choix().horizonJours())
                        .horizon(services.horloge().aujourdhui()));
        recommandeur.registre().exiger(demande.code());
        return services.unite().executer(() -> enregistrer(commande, verdict, demande));
    }

    private DecisionEnregistreeVue enregistrer(DeciderRecommandationCommande commande, DecisionRecommandation.Verdict verdict,
                                               Recommandeur.Demande demande) {
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.ECRIRE);
        if (!cycle.revision().version().equals(commande.versionLue())) {
            throw cycle.revision().concurrente();
        }
        Recommandeur.Resultat resultat = recommandeur.recommander(commande.locataire(), commande.cycle(),
                new MenusDuCycleVue(cycle.site(), cycle.menus(), cycle.planification().debut()), demande);
        Proposition proposition = resultat.recommandations().propositions().stream()
                .filter(propose -> propose.cle().equals(commande.choix().cle())).findFirst().orElseThrow(PropositionPerimee::new);
        DecisionRecommandation.NomsMets noms = new DecisionRecommandation.NomsMets(proposition.remplace().map(resultat.noms()::get),
                resultat.noms().getOrDefault(proposition.propose(), proposition.propose().valeur().toString()));
        DecisionRecommandation decision = new DecisionRecommandation(new DecisionRecommandationId(services.generateur().nouveau()),
                commande.locataire(), commande.cycle(), proposition, noms, verdict, commande.versionLue().numero());
        if (decision.modifieLeCycle()) {
            cycle.accepter(proposition.repas().repas(), proposition.appliquer(cycle.menus().choix(proposition.repas().repas())),
                    CycleMenus.Remplacement.recommandation(proposition.propose(), verdict.motif()),
                    new Modification(commande.versionLue(), commande.auteur(), verdict.acte().le()));
            acces.cycles().enregistrer(cycle, commande.versionLue());
        }
        long version = cycle.revision().version().numero();
        services.decisions().ajouter(new DecisionRecommandation(decision.id(), decision.locataire(), decision.cycle(), proposition,
                noms, verdict, version));
        return new DecisionEnregistreeVue(decision.id().valeur(), version);
    }

    private static DecisionProposition decision(String texte) {
        return Arrays.stream(DecisionProposition.values()).filter(valeur -> valeur.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("decision", DECISION_INVALIDE));
    }
}
