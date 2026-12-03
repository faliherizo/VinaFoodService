package ca.vinaitsolution.vinafoodservice.locataire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Règles d'activation (MT-10 a, règle 2) : on ne désactive qu'un module connu, jamais un module du socle, et jamais un module
 * dont dépend un module qui reste actif. Offres (MT-10 b, règles 2 à 4) : composition fermée sur ses dépendances, modules activables
 * bornés par l'offre. Socle et dépendances sont des données de configuration.
 */
public record PolitiqueActivationModules(Set<CodeModule> connus, Set<CodeModule> socle, Map<CodeModule, Set<CodeModule>> dependances) {

    static final String CHAMP = "inactifs";
    static final String INCLUS = "modulesInclus";
    static final String OPTIONNELS = "modulesOptionnels";
    static final String INCONNU = "locataire.module-inconnu";
    static final String SOCLE = "locataire.module-socle";
    static final String DEPENDANCE = "locataire.module-dependance";
    static final String HORS_OFFRE = "locataire.module-hors-offre";
    static final String DEPENDANCE_HORS_OFFRE = "locataire.offre.dependance-hors-offre";

    public PolitiqueActivationModules {
        connus = Set.copyOf(connus);
        socle = Set.copyOf(socle);
        dependances = Map.copyOf(dependances);
    }

    public boolean estSocle(CodeModule module) {
        return socle.contains(module);
    }

    public Set<CodeModule> dependancesDe(CodeModule module) {
        return dependances.getOrDefault(module, Set.of());
    }

    /** Refuse, toutes erreurs rapportées en une fois sur le champ {@code inactifs}, une désactivation contraire aux règles. */
    public void verifier(Set<CodeModule> inactifs) {
        Stream<String> requis = connus.stream().filter(module -> !inactifs.contains(module))
                .filter(actif -> dependancesDe(actif).stream().anyMatch(inactifs::contains)).map(module -> DEPENDANCE);
        refuser(Stream.concat(horsCatalogue(inactifs, CHAMP), requis.map(code -> new ErreurChamp(CHAMP, code))));
    }

    /** Refuse l'activation d'un module que l'offre du tenant ne permet pas (MT-10 b, règle 4). */
    public void verifierAbonnement(Set<CodeModule> inactifs, CompositionOffre offre) {
        boolean horsOffre = connus.stream().filter(module -> !inactifs.contains(module))
                .anyMatch(actif -> !estSocle(actif) && !offre.permet(actif));
        refuser(horsOffre ? Stream.of(new ErreurChamp(CHAMP, HORS_OFFRE)) : Stream.empty());
    }

    /** Refuse une composition d'offre contraire à la règle 2 de MT-10 b, chaque erreur sur le champ fautif. */
    public void verifierComposition(CompositionOffre offre) {
        Set<CodeModule> permis = new HashSet<>(socle);
        permis.addAll(offre.inclus());
        Stream<ErreurChamp> inclus = Stream.concat(horsCatalogue(offre.inclus(), INCLUS), dependancesManquantes(offre.inclus(), permis, INCLUS));
        permis.addAll(offre.optionnels());
        Stream<ErreurChamp> optionnels = Stream.concat(horsCatalogue(offre.optionnels(), OPTIONNELS),
                dependancesManquantes(offre.optionnels(), permis, OPTIONNELS));
        refuser(Stream.concat(inclus, optionnels));
    }

    /** Modules désactivés à l'attribution d'une offre : tout ce qui n'est ni socle ni inclus (les optionnels démarrent inactifs). */
    public Set<CodeModule> inactifsALAttribution(CompositionOffre offre) {
        return connus.stream().filter(module -> !estSocle(module) && !offre.inclus().contains(module)).collect(Collectors.toSet());
    }

    private Stream<ErreurChamp> horsCatalogue(Set<CodeModule> modules, String champ) {
        Stream<String> inconnus = modules.stream().filter(module -> !connus.contains(module)).map(module -> INCONNU);
        Stream<String> duSocle = modules.stream().filter(socle::contains).map(module -> SOCLE);
        return Stream.concat(inconnus, duSocle).map(code -> new ErreurChamp(champ, code));
    }

    private Stream<ErreurChamp> dependancesManquantes(Set<CodeModule> modules, Set<CodeModule> permis, String champ) {
        boolean manquante = modules.stream().anyMatch(module -> !permis.containsAll(dependancesDe(module)));
        return manquante ? Stream.of(new ErreurChamp(champ, DEPENDANCE_HORS_OFFRE)) : Stream.empty();
    }

    private static void refuser(Stream<ErreurChamp> erreurs) {
        List<ErreurChamp> distinctes = erreurs.distinct().toList();
        if (!distinctes.isEmpty()) {
            throw new ValidationEchouee(distinctes);
        }
    }
}
