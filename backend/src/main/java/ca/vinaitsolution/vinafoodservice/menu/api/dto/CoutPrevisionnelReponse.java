package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Coût prévisionnel par convive d'un cycle à la date des prix (EF-11) : par repas, par jour, du cycle et moyen par jour ; un montant
 * partiel est un minimum (« au moins »). {@code regle} est la stratégie appliquée, {@code facteurs} explique le calcul (ADR 0104) ; chaque
 * repas dit l'origine de ses parts et rend ses choix tels qu'ils sont servis (VF-89). Les mets sans coût complet sont listés.
 */
public record CoutPrevisionnelReponse(LocalDate date, String regle, Facteurs facteurs, BigDecimal cout, boolean estPartiel,
                                      BigDecimal moyenneParJour, List<Jour> jours, List<Mets> mets, List<UUID> metsIncomplets) {

    /** Stratégie retenue par le tenant et nombre de repas pondérés par la popularité ou revenus aux parts égales. */
    public record Facteurs(String strategie, long repasParPopularite, long repasPartsEgales) {
    }

    /** Coût d'un jour du cycle et de ses repas. */
    public record Jour(int jour, BigDecimal cout, boolean estPartiel, List<Repas> repas) {
    }

    /** Coût par convive d'un repas, origine de ses parts ({@code POPULARITE} ou {@code PARTS_EGALES}) et ses choix servis. */
    public record Repas(UUID typeRepasId, BigDecimal cout, boolean estPartiel, String ponderation, List<Choix> choix) {
    }

    /**
     * Choix d'un repas tel qu'il est servi : coût par portion (nul sans coût), partiel, cause d'un coût absent ou partiel
     * ({@code SANS_VERSION_ACTIVE}, {@code VARIANTE_NON_PREVUE}, {@code COUT_PARTIEL} ; nulle sinon) et part dans le coût par convive.
     */
    public record Choix(UUID recetteId, List<SubstitutionReponse> substitutions, BigDecimal coutParPortion, boolean estPartiel,
                        String cause, BigDecimal part) {
    }

    /** Coût par portion d'un mets servi au site du cycle (composition prévue : aucune substitution). */
    public record Mets(UUID recetteId, List<SubstitutionReponse> substitutions, BigDecimal coutParPortion, boolean estPartiel) {
    }
}
