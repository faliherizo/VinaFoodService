package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.List;

/** Contenu d'un fichier tabulaire contrôlé aux frontières : ses lignes de données, dans l'ordre du fichier. */
public record TableauLu(List<LigneLue> lignes) {

    public TableauLu {
        lignes = List.copyOf(lignes);
    }
}
