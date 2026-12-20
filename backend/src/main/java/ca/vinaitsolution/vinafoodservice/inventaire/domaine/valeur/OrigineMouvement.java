package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/** Origine d'un mouvement : son type et l'identifiant de l'objet d'origine. Une origine et une denrée n'écrivent qu'un mouvement. */
public record OrigineMouvement(TypeOrigine type, UUID id) {

    public OrigineMouvement {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }

    /**
     * Origine d'un article servi d'une demande de traiteur (ADR 0145) : dérivée de la demande et du rang de l'article, pour que le
     * rejeu n'écrive rien et que la valeur sortie se relise (ADR 0176).
     */
    public static OrigineMouvement traiteur(UUID demande, int rang) {
        return new OrigineMouvement(TypeOrigine.TRAITEUR, UUID.nameUUIDFromBytes(("traiteur:" + demande + ":" + rang)
                .getBytes(StandardCharsets.UTF_8)));
    }
}
