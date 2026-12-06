package ca.vinaitsolution.vinafoodservice.integration.domaine.service;

import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneCommandee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEcart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Exactitude de l'avis de livraison contre la commande (EF-41, ADR 0158) : chaque ligne annoncée est rapprochée de la ligne commandée
 * de même code, ou de celle qu'elle déclare remplacer ; chaque ligne commandée restée sans annonce est manquante. Chaque constat porte
 * les deux lignes qui le fondent (recommandation explicable, ADR 0104). Les constats suivent l'ordre de l'avis, puis les manquants dans
 * l'ordre de la commande.
 */
public final class ComparaisonAvis {

    private ComparaisonAvis() {
    }

    public static List<Ecart> comparer(List<LigneCommandee> commandees, List<LigneAvis> annoncees) {
        Map<CodeProduit, LigneCommandee> parCode = commandees.stream().collect(Collectors.toMap(LigneCommandee::code,
                Function.identity(), (premiere, seconde) -> premiere, LinkedHashMap::new));
        Set<CodeProduit> couvertes = new HashSet<>();
        List<Ecart> ecarts = new ArrayList<>();
        for (LigneAvis annoncee : annoncees) {
            ecarts.add(constater(annoncee, parCode, couvertes));
        }
        parCode.values().stream().filter(commandee -> !couvertes.contains(commandee.code()))
                .forEach(commandee -> ecarts.add(new Ecart(TypeEcart.MANQUANT, Optional.of(commandee), Optional.empty())));
        return List.copyOf(ecarts);
    }

    /** L'avis est-il conforme : chaque constat est {@link TypeEcart#CONFORME} ? */
    public static boolean estConforme(List<Ecart> ecarts) {
        return ecarts.stream().allMatch(ecart -> ecart.type() == TypeEcart.CONFORME);
    }

    private static Ecart constater(LigneAvis annoncee, Map<CodeProduit, LigneCommandee> parCode, Set<CodeProduit> couvertes) {
        Optional<LigneCommandee> remplacee = annoncee.remplace().map(parCode::get);
        if (remplacee.isPresent()) {
            couvertes.add(remplacee.get().code());
            return new Ecart(TypeEcart.SUBSTITUTION, remplacee, Optional.of(annoncee));
        }
        Optional<LigneCommandee> meme = annoncee.remplace().isPresent() ? Optional.empty() : Optional.ofNullable(parCode.get(annoncee.code()));
        if (meme.isEmpty()) {
            return new Ecart(TypeEcart.NON_COMMANDE, Optional.empty(), Optional.of(annoncee));
        }
        couvertes.add(meme.get().code());
        TypeEcart type = meme.get().quantite().compareTo(annoncee.quantite()) == 0 ? TypeEcart.CONFORME : TypeEcart.QUANTITE;
        return new Ecart(type, meme, Optional.of(annoncee));
    }
}
