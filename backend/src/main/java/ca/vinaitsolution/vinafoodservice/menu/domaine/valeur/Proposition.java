package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Changement proposé à un repas du cycle, expliqué par ses facteurs (ADR 0104) : le mets remplacé (absent : un ajout), le mets
 * proposé, son gain pour la stratégie. Un réemploi de surplus (EF-48) est <strong>daté</strong> : il vaut pour ce service seulement et
 * ne modifie pas le cycle ; les autres propositions modifient le repas du cycle, sur décision (ADR 0143).
 */
public record Proposition(CodeRecommandation strategie, RepasDate repas, Optional<RecetteId> remplace, RecetteId propose,
                          Optional<UUID> surplus, BigDecimal gain, List<Facteur> facteurs) {

    private static final String AUCUN = "-";

    public Proposition {
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(remplace, "remplace");
        Objects.requireNonNull(propose, "propose");
        Objects.requireNonNull(surplus, "surplus");
        Objects.requireNonNull(gain, "gain");
        facteurs = List.copyOf(facteurs);
    }

    /** Clé stable de la proposition : la décision la désigne, et un refus l'écarte des lectures suivantes. */
    public String cle() {
        String date = estDatee() ? repas.date().toString() : AUCUN;
        return String.join("|", strategie.valeur(), Integer.toString(repas.repas().jour()), repas.repas().typeRepas().valeur().toString(),
                remplace.map(recette -> recette.valeur().toString()).orElse(AUCUN), propose.valeur().toString(),
                surplus.map(UUID::toString).orElse(AUCUN), date);
    }

    /** Réemploi d'un surplus à un service daté : le cycle n'est pas modifié. */
    public boolean estDatee() {
        return surplus.isPresent();
    }

    /** Choix du repas une fois la proposition appliquée : le mets remplacé cède son rang, sinon le mets proposé s'ajoute. */
    public ChoixRepas appliquer(List<RecetteId> choix) {
        List<RecetteId> apres = new ArrayList<>(choix);
        int rang = remplace.map(apres::indexOf).orElse(-1);
        if (rang >= 0) {
            apres.set(rang, propose);
        } else if (!apres.contains(propose)) {
            apres.add(propose);
        }
        return new ChoixRepas(apres.stream().distinct().toList());
    }

    /** Menus du cycle une fois la proposition appliquée à son repas. */
    public MenusCycle appliquer(MenusCycle menus) {
        SortedMap<RepasDuCycle, List<RecetteId>> repasApres = new TreeMap<>(menus.repas());
        repasApres.put(repas.repas(), appliquer(menus.choix(repas.repas())).mets());
        return new MenusCycle(menus.duree(), menus.joursException(), repasApres);
    }

    /** Même proposition, ses facteurs complétés (coût lu par l'application, par exemple). */
    public Proposition avec(List<Facteur> complements) {
        List<Facteur> tous = new ArrayList<>(facteurs);
        tous.addAll(complements);
        return new Proposition(strategie, repas, remplace, propose, surplus, gain, tous);
    }
}
