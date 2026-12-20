package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Abonnés aux alertes hors requête (VF-50, ADR 0178), couche anticorruption vers l'identité : rôles du tenant, membres actifs des
 * rôles, permissions résolues d'un sujet comme pour une requête, et calcul exécuté sous ces permissions.
 */
public interface AbonnesAlertesPilotage {

    @ReferentielBorne
    List<RoleTenantVue> roles(LocataireId locataire);

    /** Sujets des comptes actifs de chaque rôle ; un rôle sans membre est absent. */
    Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> roles);

    /** Permissions effectives du sujet (aucune s'il est inconnu ou désactivé), restreintes aux modules du tenant. */
    PermissionsEffectivesVue permissions(LocataireId locataire, String sujet);

    /** Exécute le calcul comme si ces permissions étaient celles de la requête en cours, puis rétablit le contexte. */
    <T> T sous(PermissionsEffectivesVue permissions, Supplier<T> calcul);
}
