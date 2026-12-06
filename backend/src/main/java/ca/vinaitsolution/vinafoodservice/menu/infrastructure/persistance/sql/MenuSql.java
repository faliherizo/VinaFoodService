package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.sql;

import java.util.Collection;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Écritures paramétrées du module menu (aucune concaténation de valeur dans le texte des requêtes). Les tableaux d'identifiants sont
 * passés en littéral de tableau PostgreSQL ({@code {a,b}}) converti par {@code CAST} : seuls des UUID déjà typés le composent.
 */
public final class MenuSql {

    /** État, version et validation du cycle sur la version lue (ADR 0120) : 0 ligne si une autre écriture l'a dépassée. */
    public static final String MISE_A_JOUR_CYCLE = "update CycleMenusJpa c set c.etat = :etat, c.version = :version, "
            + "c.modifiePar = :par, c.modifieLe = :le, c.soumisPar = :soumisPar, c.soumisLe = :soumisLe, c.decidePar = :decidePar, "
            + "c.decideLe = :decideLe, c.commentaireRetour = :commentaire "
            + "where c.locataireId = :locataire and c.id = :id and c.version = :versionLue";

    /**
     * Journées d'exception d'un cycle encore modifiable, sur la version lue (VF-08, revue C9) : la version est incrémentée ; 0 ligne si
     * le cycle a été soumis, approuvé, ou modifié depuis la lecture.
     */
    public static final String VERROU_EXCEPTIONS = "update CycleMenusJpa c set c.version = c.version + 1 "
            + "where c.locataireId = :locataire and c.id = :id and c.version = :versionLue and c.etat in :modifiables";

    /** Repas remplacé : sa ligne est supprimée avant l'insertion des nouveaux choix. */
    public static final String SUPPRESSION_REPAS = "DELETE FROM menu.repas_cycle WHERE locataire_id = :locataire "
            + "AND cycle_id = :cycle AND jour = :jour AND type_repas_id = :typeRepas";

    /** Remplacement ajouté à l'historique (ajout seul, EF-27) ; l'identifiant de la ligne vient du générateur injecté (règle 6). */
    public static final String INSERTION_MODIFICATION = "INSERT INTO menu.modification_menu (locataire_id, id, cycle_id, jour, "
            + "type_repas_id, avant, apres, motif, auteur, le) VALUES (:locataire, :id, :cycle, :jour, :typeRepas, "
            + "CAST(:avant AS uuid[]), CAST(:apres AS uuid[]), CAST(:motif AS varchar), :auteur, :le)";

    /** Choix d'un repas remplacé. */
    public static final String INSERTION_REPAS = "INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix) "
            + "VALUES (:locataire, :cycle, :jour, :typeRepas, CAST(:choix AS uuid[]))";

    /** Préfixe de la clé du verrou consultatif des créations de règles d'un tenant (plafond, VF-08 revue). */
    public static final String CLE_VERROU_REGLES = "menu.regle_composition:";

    /** Verrou consultatif de transaction sur le hachage de la clé (tenant) : sérialise le compte et l'insertion d'une règle. */
    public static final String VERROU_REGLES = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))) AS verrou";

    /** Nouvelle règle, à la version 0. */
    public static final String INSERTION_REGLE = "INSERT INTO menu.regle_composition (locataire_id, id, strategie, familles, "
            + "accords_premiere, accords_seconde, seuil, types_repas, types_plat, severite, est_active, version, modifie_par, "
            + "modifie_le) VALUES (:locataire, :id, :strategie, CAST(:familles AS uuid[]), CAST(:premieres AS uuid[]), "
            + "CAST(:secondes AS uuid[]), CAST(:seuil AS integer), CAST(:typesRepas AS uuid[]), CAST(:typesPlat AS uuid[]), "
            + ":severite, :estActive, :version, :par, :le)";

    /** Règle modifiée sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_REGLE = "UPDATE menu.regle_composition SET strategie = :strategie, "
            + "familles = CAST(:familles AS uuid[]), accords_premiere = CAST(:premieres AS uuid[]), "
            + "accords_seconde = CAST(:secondes AS uuid[]), seuil = CAST(:seuil AS integer), types_repas = CAST(:typesRepas AS uuid[]), "
            + "types_plat = CAST(:typesPlat AS uuid[]), severite = :severite, est_active = :estActive, version = :version, "
            + "modifie_par = :par, modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Premier classement d'un mets : sans effet si une écriture concurrente l'a déjà inséré (ADR 0040). */
    public static final String INSERTION_CLASSEMENT = "INSERT INTO menu.classement_mets (locataire_id, recette_id, familles, version, "
            + "modifie_par, modifie_le) VALUES (:locataire, :recette, CAST(:familles AS uuid[]), :version, :par, :le) "
            + "ON CONFLICT (locataire_id, recette_id) DO NOTHING";

    /** Classement remplacé sur la version lue (ADR 0040). */
    public static final String MISE_A_JOUR_CLASSEMENT = "UPDATE menu.classement_mets SET familles = CAST(:familles AS uuid[]), "
            + "version = :version, modifie_par = :par, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND recette_id = :recette AND version = :versionLue";

    private MenuSql() {
    }

    /** Littéral de tableau PostgreSQL d'identifiants typés, dans l'ordre reçu. */
    public static String tableau(Collection<UUID> identifiants) {
        return identifiants.stream().map(UUID::toString).collect(Collectors.joining(",", "{", "}"));
    }
}
