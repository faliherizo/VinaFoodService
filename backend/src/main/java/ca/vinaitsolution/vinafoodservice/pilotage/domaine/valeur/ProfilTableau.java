package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Profils des tableaux de bord (EF-60, ADR 0141) : des horizons du domaine, pas des rôles. Chacun fixe la période des indicateurs
 * de période, la comparaison à la période précédente et le périmètre ; les permissions de l'utilisateur décident des profils qu'il
 * voit. Terrain : un site, le jour même. Gestionnaire : les sites de la portée, la semaine (lundi ISO). Direction : les sites de la
 * portée, le mois comparé au précédent. Organisation : le tenant entier consolidé, le mois comparé au précédent.
 */
public enum ProfilTableau {
    TERRAIN(Periodicite.QUOTIDIENNE, PerimetreTableau.SITE, false),
    GESTIONNAIRE(Periodicite.HEBDOMADAIRE, PerimetreTableau.PORTEE, false),
    DIRECTION(Periodicite.MENSUELLE, PerimetreTableau.PORTEE, true),
    ORGANISATION(Periodicite.MENSUELLE, PerimetreTableau.TENANT, true);

    private final Periodicite periodicite;
    private final PerimetreTableau perimetre;
    private final boolean compare;

    ProfilTableau(Periodicite periodicite, PerimetreTableau perimetre, boolean compare) {
        this.periodicite = periodicite;
        this.perimetre = perimetre;
        this.compare = compare;
    }

    public Periodicite periodicite() {
        return periodicite;
    }

    public PerimetreTableau perimetre() {
        return perimetre;
    }

    /** La période en cours, qui contient ce jour. */
    public Periode periode(LocalDate aujourdhui) {
        return periodicite.periode(aujourdhui);
    }

    /** La période précédente, pour un profil qui compare ; vide sinon. */
    public Optional<Periode> periodeComparee(LocalDate aujourdhui) {
        return compare ? Optional.of(periodicite.decaler(periode(aujourdhui), -1)) : Optional.empty();
    }

    /**
     * Le terrain s'ouvre à qui lit au moins un indicateur ; le gestionnaire et la direction, à qui lit les rapports ;
     * l'organisation, à qui les lit sur le tenant entier.
     */
    public boolean estOffert(AccesTableau acces) {
        return switch (perimetre) {
            case SITE -> acces.litUnIndicateur();
            case PORTEE -> acces.litUnIndicateur() && acces.litLesRapports();
            case TENANT -> acces.litUnIndicateur() && acces.litLeTenantEntier();
        };
    }

    /** Profils offerts, dans l'ordre du plus proche du terrain au plus consolidé. */
    public static List<ProfilTableau> offerts(AccesTableau acces) {
        return Arrays.stream(values()).filter(profil -> profil.estOffert(acces)).toList();
    }

    public static Optional<ProfilTableau> parNom(String nom) {
        return Arrays.stream(values()).filter(profil -> profil.name().equals(nom)).findFirst();
    }
}
