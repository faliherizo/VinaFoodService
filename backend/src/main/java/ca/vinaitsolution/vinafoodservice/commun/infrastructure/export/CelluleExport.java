package ca.vinaitsolution.vinafoodservice.commun.infrastructure.export;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Cellule d'un tableau exporté : son texte, et sa valeur quand elle est numérique (cellule numérique d'un classeur, jamais neutralisée). */
public record CelluleExport(String texte, Optional<BigDecimal> nombre) {

    public CelluleExport {
        Objects.requireNonNull(texte, "texte");
        Objects.requireNonNull(nombre, "nombre");
    }

    public static CelluleExport de(String texte) {
        return new CelluleExport(texte, Optional.empty());
    }

    public static CelluleExport nombre(BigDecimal nombre) {
        return new CelluleExport(nombre.toPlainString(), Optional.of(nombre));
    }

    public static CelluleExport entier(long nombre) {
        return nombre(BigDecimal.valueOf(nombre));
    }
}
