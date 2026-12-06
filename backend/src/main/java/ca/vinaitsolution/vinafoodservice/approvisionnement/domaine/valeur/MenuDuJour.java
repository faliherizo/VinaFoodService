package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Menu approuvé servi au site un jour donné (VF-08) : ses repas. */
public record MenuDuJour(LocalDate jour, List<RepasPrevu> repas) {

    public MenuDuJour {
        Objects.requireNonNull(jour, "jour");
        repas = List.copyOf(repas);
    }
}
