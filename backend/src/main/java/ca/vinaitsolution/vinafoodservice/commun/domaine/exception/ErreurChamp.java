package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.util.Objects;

/** Erreur rattachée à un champ de la demande : chemin du champ et code stable, jamais la valeur reçue. */
public record ErreurChamp(String champ, String code) {

    public ErreurChamp {
        Objects.requireNonNull(champ, "champ");
        Objects.requireNonNull(code, "code");
    }
}
