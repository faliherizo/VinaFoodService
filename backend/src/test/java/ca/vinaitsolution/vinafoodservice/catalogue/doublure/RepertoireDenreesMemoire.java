package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutritionRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Doublure du port publié {@link RepertoireDenrees}, lue dans la doublure d'écriture des denrées ; mêmes garanties (contrat). */
public final class RepertoireDenreesMemoire implements RepertoireDenrees {

    private final DenreeRepositoryMemoire denrees;

    public RepertoireDenreesMemoire(DenreeRepositoryMemoire denrees) {
        this.denrees = denrees;
    }

    @Override
    public List<DenreeRepertorieeVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
        if (identifiants.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        return du(locataire).stream().filter(denree -> identifiants.contains(denree.id().valeur())).map(RepertoireDenreesMemoire::vue)
                .toList();
    }

    @Override
    public Set<UUID> contenantAllergene(LocataireId locataire, String allergeneId) {
        UUID allergene = UUID.fromString(allergeneId);
        Set<UUID> contenant = du(locataire).stream().filter(denree -> denree.contenu().fiche().allergenes().keySet().stream()
                .anyMatch(declare -> declare.valeur().equals(allergene))).map(denree -> denree.id().valeur()).collect(Collectors.toSet());
        if (contenant.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        return contenant;
    }

    @Override
    public List<DenreeRepertorieeVue> parCodes(LocataireId locataire, Set<String> codes) {
        if (codes.size() > IDENTIFIANTS_MAX) {
            throw new LectureDenreesTropVaste();
        }
        Set<String> majuscules = codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
        return du(locataire).stream().filter(denree -> majuscules.contains(denree.contenu().fiche().code().valeur()))
                .map(RepertoireDenreesMemoire::vue).toList();
    }

    @Override
    public List<DenreeRepertorieeVue> rechercher(LocataireId locataire, String texte) {
        String motif = texte.toLowerCase(Locale.ROOT);
        return du(locataire).stream().filter(denree -> denree.contenu().estActive())
                .filter(denree -> minuscules(denree.contenu().fiche().nom().valeur()).contains(motif)
                        || minuscules(denree.contenu().fiche().code().valeur()).contains(motif))
                .sorted(Comparator.comparing((Denree denree) -> minuscules(denree.contenu().fiche().nom().valeur()))
                        .thenComparing(denree -> denree.contenu().fiche().code().valeur()))
                .limit(PROPOSITIONS_MAX).map(RepertoireDenreesMemoire::vue).toList();
    }

    private List<Denree> du(LocataireId locataire) {
        return denrees.toutes().stream().filter(denree -> denree.locataire().equals(locataire)).toList();
    }

    private static String minuscules(String texte) {
        return texte.toLowerCase(Locale.ROOT);
    }

    private static DenreeRepertorieeVue vue(Denree denree) {
        return new DenreeRepertorieeVue(denree.id().valeur(), denree.contenu().fiche().code().valeur(),
                denree.contenu().fiche().nom().valeur(), denree.contenu().estActive(),
                denree.contenu().fiche().categorie().valeur(), denree.identite().unitePrincipale().valeur(),
                denree.contenu().conversions().entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().valeur(),
                        entree -> entree.getValue().valeur())),
                denree.contenu().fiche().allergenes().entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().valeur(),
                        entree -> entree.getValue().name())),
                denree.contenu().valeursNutritives().map(RepertoireDenreesMemoire::nutrition));
    }

    private static NutritionRepertorieeVue nutrition(ValeursNutritives valeurs) {
        return new NutritionRepertorieeVue(valeurs.base().name(),
                valeurs.portion().map(portion -> new PortionVue(portion.valeur(), portion.unite().valeur())),
                valeurs.quantites().entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().name(), Map.Entry::getValue)));
    }
}
