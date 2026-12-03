package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Types de champ d'un formulaire (MT-06 b, règle 1) : stratégies fermées du code, contrôlées côté serveur à la saisie. */
public enum TypeChamp {
    TEXTE,
    NOMBRE,
    DATE,
    BOOLEEN,
    LISTE;

    public static Optional<TypeChamp> parNom(String nom) {
        return Arrays.stream(values()).filter(type -> type.name().equals(nom)).findFirst();
    }
}
