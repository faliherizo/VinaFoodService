package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Compositions des recettes dans la version en vigueur à la fin d'un jour (VF-24, couche anticorruption vers le bottin) ; une
 * recette sans version en vigueur ce jour-là est absente. La demande est découpée par lots de 500 recettes.
 */
public interface CompositionsDateesCout {

    List<CompositionVue> enVigueur(LocataireId locataire, Set<UUID> recettes, LocalDate jour);
}
