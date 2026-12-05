package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Coût prévisionnel par convive d'un cycle à la date des prix (EF-11) : par repas, par jour, du cycle et moyen par jour ; un montant
 * partiel est un minimum (« au moins »). Les mets sans coût complet sont listés.
 */
public record CoutPrevisionnelReponse(LocalDate date, String regle, BigDecimal cout, boolean estPartiel, BigDecimal moyenneParJour,
                                      List<Jour> jours, List<Mets> mets, List<UUID> metsIncomplets) {

    /** Coût d'un jour du cycle et de ses repas. */
    public record Jour(int jour, BigDecimal cout, boolean estPartiel, List<Repas> repas) {
    }

    /** Coût par convive d'un repas. */
    public record Repas(UUID typeRepasId, BigDecimal cout, boolean estPartiel) {
    }

    /** Coût par portion d'un mets au site du cycle. */
    public record Mets(UUID recetteId, BigDecimal coutParPortion, boolean estPartiel) {
    }
}
