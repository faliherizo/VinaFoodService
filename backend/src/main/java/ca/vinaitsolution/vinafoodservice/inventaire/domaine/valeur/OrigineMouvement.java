package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Origine d'un mouvement : son type et l'identifiant de l'objet d'origine. Une origine et une denrée n'écrivent qu'un mouvement. */
public record OrigineMouvement(TypeOrigine type, UUID id) {

    public OrigineMouvement {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }
}
