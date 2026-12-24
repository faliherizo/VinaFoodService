package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Mets dont on veut les variantes servables (VF-89) : les choix d'un repas, tels que saisis (un élément absent est refusé). */
public record VariantesMetsRequete(LocataireId locataire, List<UUID> recettes) {

    public VariantesMetsRequete {
        recettes = Collections.unmodifiableList(new ArrayList<>(recettes));
    }
}
