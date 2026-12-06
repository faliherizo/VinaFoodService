package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReemploiIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SurplusAReemployer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Réemploi des surplus (EF-48, séquence S6) : chaque surplus encore utilisable est proposé au premier repas de l'horizon, après son
 * jour et au plus tard à sa date limite, qui offre le même mets ou un mets du même type de plat (celui-ci est remplacé pour ce
 * service). Les jours d'événement sont écartés, et le changement doit être admis par les règles actives. Le réemploi est daté : il ne
 * modifie pas le cycle. Sans repas admissible, le surplus est « sans réemploi » et la suite conseillée est de le congeler avant sa date
 * limite (ADR 0143).
 */
public final class PolitiqueReemploiSurplus implements PolitiqueRecommandation {

    public static final CodeRecommandation CODE = new CodeRecommandation("reemploi-surplus");

    @Override
    public CodeRecommandation code() {
        return CODE;
    }

    @Override
    public boolean exigeSurplus() {
        return true;
    }

    @Override
    public Recommandations recommander(ContexteRecommandation contexte) {
        Facteur evenements = new Facteur("joursEvenementEcartes", Long.toString(contexte.evenements()));
        List<Proposition> propositions = new ArrayList<>();
        List<ReemploiIntrouvable> introuvables = new ArrayList<>();
        contexte.surplus().stream().sorted(Comparator.comparing(SurplusAReemployer::limite).thenComparing(SurplusAReemployer::id))
                .forEach(surplus -> {
                    List<RepasDate> fenetre = fenetre(contexte, surplus);
                    fenetre.stream().map(repas -> proposer(contexte, surplus, repas, evenements)).flatMap(Optional::stream).findFirst()
                            .ifPresentOrElse(propositions::add, () -> introuvables.add(new ReemploiIntrouvable(surplus.id(),
                                    surplus.recette(), surplus.portions(), surplus.limite(), List.of(new Facteur("utiliserAuPlusTard",
                                    surplus.limite().toString()), new Facteur("repasExamines", Integer.toString(fenetre.size())),
                                    evenements))));
                });
        return new Recommandations(Recommandations.meilleures(propositions), introuvables, List.of(new Facteur("evenements",
                Long.toString(contexte.evenements()))));
    }

    /** Repas ordinaires de l'horizon, du lendemain du surplus à sa date limite. */
    private static List<RepasDate> fenetre(ContexteRecommandation contexte, SurplusAReemployer surplus) {
        LocalDate des = surplus.jour().plusDays(1);
        return contexte.repasOrdinaires().stream()
                .filter(repas -> !repas.date().isBefore(des) && !repas.date().isAfter(surplus.limite())).toList();
    }

    private static Optional<Proposition> proposer(ContexteRecommandation contexte, SurplusAReemployer surplus, RepasDate repas,
                                                  Facteur evenements) {
        List<RecetteId> choix = contexte.menus().choix(repas.repas());
        boolean memeMets = choix.contains(surplus.recette());
        Optional<RecetteId> remplace = memeMets ? Optional.of(surplus.recette())
                : contexte.type(surplus.recette()).flatMap(type -> choix.stream()
                .filter(mets -> contexte.type(mets).filter(type::equals).isPresent()).findFirst());
        return remplace.map(cible -> new Proposition(CODE, repas, Optional.of(cible), surplus.recette(), Optional.of(surplus.id()),
                        surplus.portions(), List.of(new Facteur("surplusPortions", surplus.portions().stripTrailingZeros().toPlainString()),
                        new Facteur("utiliserAuPlusTard", surplus.limite().toString()), new Facteur("memeMets", Boolean.toString(memeMets)),
                        evenements, REGLES_RESPECTEES)))
                .filter(proposition -> contexte.admission().admet(proposition.appliquer(contexte.menus())));
    }
}
