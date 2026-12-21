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

    /**
     * Origine du retour d'un transfert annulé en transit au site émetteur (VF-58, ADR 0185) : dérivée du transfert, distincte de sa
     * sortie, pour que le retour ne s'écrive qu'une fois par denrée.
     */
    public static OrigineMouvement retourTransfert(UUID transfert) {
        return new OrigineMouvement(TypeOrigine.TRANSFERT, UUID.nameUUIDFromBytes(("retour-transfert:" + transfert)
                .getBytes(StandardCharsets.UTF_8)));
    }
}
