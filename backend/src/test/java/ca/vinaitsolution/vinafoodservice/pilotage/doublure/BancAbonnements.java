package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.MarquerAvisLuGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerAbonnementsRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerMesAbonnementsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireAbonnementsRolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMesAbonnementsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.MesAvisGestionnaire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Banc des abonnements et des avis d'alertes (VF-50) sur le banc des alertes : abonnements et avis en mémoire, rôles et membres
 * fixés, permissions par sujet ; un calcul « sous » des permissions remplace, le temps du calcul, celles du banc.
 */
public final class BancAbonnements {

    public final BancAlertes alertes;
    public final AbonnementsAlertesMemoire abonnements = new AbonnementsAlertesMemoire();
    public final AvisAlertesMemoire avis = new AvisAlertesMemoire();
    public final List<RoleTenantVue> roles = new ArrayList<>();
    public final Map<UUID, Set<String>> membres = new HashMap<>();
    public final Map<String, PermissionsEffectivesVue> permissionsParSujet = new HashMap<>();
    public int calculs;
    /** Événements publiés par l'émission (destinataires avisés, VF-59) et par la lecture d'un avis (VF-77). */
    public final List<EvenementDomaine> publies = new ArrayList<>();

    public BancAbonnements(BancAlertes alertes) {
        this.alertes = alertes;
    }

    public AbonnesAlertesPilotage abonnes() {
        return new AbonnesAlertesPilotage() {
            @Override
            public List<RoleTenantVue> roles(LocataireId locataire) {
                return List.copyOf(roles);
            }

            @Override
            public Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> demandes) {
                return membres.entrySet().stream().filter(entree -> demandes.contains(entree.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            }

            @Override
            public PermissionsEffectivesVue permissions(LocataireId locataire, String sujet) {
                return permissionsParSujet.getOrDefault(sujet, PermissionsEffectivesVue.aucune());
            }

            @Override
            public <T> T sous(PermissionsEffectivesVue permissions, Supplier<T> calcul) {
                calculs++;
                Map<String, Optional<Set<UUID>>> precedentes = new HashMap<>(alertes.permissions);
                alertes.permissions.clear();
                permissions.parInstallation().forEach((permission, sites) -> alertes.permissions.put(permission, Optional.of(sites)));
                permissions.toutLeTenant().forEach(permission -> alertes.permissions.put(permission, Optional.empty()));
                try {
                    return calcul.get();
                } finally {
                    alertes.permissions.clear();
                    alertes.permissions.putAll(precedentes);
                }
            }
        };
    }

    public RemplacerAbonnementsRoleGestionnaire.References references() {
        return new RemplacerAbonnementsRoleGestionnaire.References(abonnes(), locataire -> alertes.sites());
    }

    public LireMesAbonnementsGestionnaire lireMiens() {
        return new LireMesAbonnementsGestionnaire(alertes.calcul(), abonnements);
    }

    public RemplacerMesAbonnementsGestionnaire remplacerMiens() {
        return new RemplacerMesAbonnementsGestionnaire(alertes.calcul(), abonnements, alertes.horloge);
    }

    public LireAbonnementsRolesGestionnaire lireRoles() {
        return new LireAbonnementsRolesGestionnaire(references(), abonnements);
    }

    public RemplacerAbonnementsRoleGestionnaire remplacerRole() {
        return new RemplacerAbonnementsRoleGestionnaire(references(), abonnements, alertes.portee(), alertes.horloge);
    }

    public EmettreAvisAlertesGestionnaire emettre() {
        return new EmettreAvisAlertesGestionnaire(abonnements, abonnes(), new EmettreAvisAlertesGestionnaire.Calcul(alertes.calcul(),
                alertes.lecture), new EmettreAvisAlertesGestionnaire.Emission(avis, avis,
                new EmettreAvisAlertesGestionnaire.Services(UUID::randomUUID, alertes.horloge, publies::add)));
    }

    public MesAvisGestionnaire mesAvis() {
        return new MesAvisGestionnaire(avis, locataire -> alertes.sites());
    }

    public AvisNonLusGestionnaire avisNonLus() {
        return new AvisNonLusGestionnaire(avis);
    }

    public MarquerAvisLuGestionnaire marquer() {
        return new MarquerAvisLuGestionnaire(avis, alertes.horloge, publies::add);
    }

    /** Permissions de lecture des sources : tout le tenant, ou ces seuls sites. */
    public static PermissionsEffectivesVue lecteur(Set<String> permissions, Optional<Set<UUID>> sites) {
        return sites.map(seuls -> new PermissionsEffectivesVue(Set.of(), permissions.stream()
                .collect(Collectors.toMap(permission -> permission, permission -> seuls))))
                .orElseGet(() -> new PermissionsEffectivesVue(permissions, Map.of()));
    }
}
