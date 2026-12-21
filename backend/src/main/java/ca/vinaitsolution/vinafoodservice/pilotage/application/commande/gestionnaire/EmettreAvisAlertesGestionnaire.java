package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Émission des avis d'alertes d'un tenant (VF-50, ADR 0178) : chaque abonné — personne abonnée, ou membre actif d'un rôle abonné —
 * reçoit un avis de chaque alerte encore nouvelle (aucun accusé) que l'une de ses cibles couvre, calculée sous ses propres
 * permissions par le calcul de la liste (VF-14, VF-34b), une fois par jeu de permissions distinct. Une alerte déjà avisée à ce
 * destinataire ne l'est plus ; au plus {@value #AVIS_PAR_DESTINATAIRE} avis par destinataire et par passage, les plus graves
 * d'abord, le reste au passage suivant. Les destinataires d'au moins un avis ajouté sont publiés ({@link AvisAlertesEmis}) : leur
 * résumé par courriel se prépare après la validation de l'émission (VF-59, ADR 0186).
 */
public class EmettreAvisAlertesGestionnaire {

    public static final int AVIS_PAR_DESTINATAIRE = 200;

    /** Calcul des alertes sous une portée, dans une lecture unique. */
    public record Calcul(CalculAlertes alertes, LectureUniquePilotage lecture) {

        public Calcul {
            Objects.requireNonNull(alertes, "alertes");
            Objects.requireNonNull(lecture, "lecture");
        }
    }

    /** Avis : déjà émis, à émettre, et services de l'émission. */
    public record Emission(AvisAlertesLecture lecture, AvisAlertesRepository avis, Services services) {

        public Emission {
            Objects.requireNonNull(lecture, "lecture");
            Objects.requireNonNull(avis, "avis");
            Objects.requireNonNull(services, "services");
        }
    }

    /** Identifiants, horloge, publication des destinataires avisés (résumé par courriel, VF-59). */
    public record Services(GenerateurIdentifiant identifiants, Horloge horloge, PublicateurEvenements publicateur) {

        public Services {
            Objects.requireNonNull(identifiants, "identifiants");
            Objects.requireNonNull(horloge, "horloge");
            Objects.requireNonNull(publicateur, "publicateur");
        }
    }

    private final AbonnementsAlertesRepository abonnements;
    private final AbonnesAlertesPilotage abonnes;
    private final Calcul calcul;
    private final Emission emission;

    public EmettreAvisAlertesGestionnaire(AbonnementsAlertesRepository abonnements, AbonnesAlertesPilotage abonnes, Calcul calcul,
                                          Emission emission) {
        this.abonnements = Objects.requireNonNull(abonnements, "abonnements");
        this.abonnes = Objects.requireNonNull(abonnes, "abonnes");
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.emission = Objects.requireNonNull(emission, "emission");
    }

    /** @return le nombre d'avis ajoutés */
    public int traiter(EmettreAvisAlertesCommande commande) {
        LocataireId locataire = commande.locataire();
        Map<String, List<AbonnementAlertes>> parDestinataire = destinataires(locataire, abonnements.tous(locataire));
        Map<PermissionsEffectivesVue, List<String>> parPermissions = parDestinataire.keySet().stream().collect(
                Collectors.groupingBy(sujet -> abonnes.permissions(locataire, sujet), LinkedHashMap::new, Collectors.toList()));
        Instant le = emission.services().horloge().maintenant();
        List<AvisAlerte> avis = new ArrayList<>();
        parPermissions.forEach((permissions, sujets) -> {
            List<Alerte> nouvelles = nouvelles(locataire, permissions);
            sujets.forEach(sujet -> avis.addAll(avisDe(locataire, Map.entry(sujet, parDestinataire.get(sujet)), nouvelles, le)));
        });
        if (avis.isEmpty()) {
            return 0;
        }
        List<AvisAlerte> ajoutes = emission.avis().emettre(locataire, avis);
        if (!ajoutes.isEmpty()) {
            emission.services().publicateur().publier(new AvisAlertesEmis(locataire, ajoutes.stream().map(AvisAlerte::destinataire)
                    .collect(Collectors.toSet())));
        }
        return ajoutes.size();
    }

    /** Abonnements qui valent pour chaque destinataire, par sujet (ordre stable). */
    private Map<String, List<AbonnementAlertes>> destinataires(LocataireId locataire, List<AbonnementAlertes> tous) {
        Set<UUID> roles = tous.stream().map(AbonnementAlertes::abonne).filter(Abonne::estRole).map(Abonne::role).collect(Collectors.toSet());
        Map<UUID, Set<String>> membres = roles.isEmpty() ? Map.of() : abonnes.membres(locataire, roles);
        Map<String, List<AbonnementAlertes>> parSujet = new TreeMap<>();
        for (AbonnementAlertes abonnement : tous) {
            Abonne abonne = abonnement.abonne();
            Set<String> sujets = abonne.estRole() ? membres.getOrDefault(abonne.role(), Set.of()) : Set.of(abonne.reference());
            sujets.forEach(sujet -> parSujet.computeIfAbsent(sujet, cle -> new ArrayList<>()).add(abonnement));
        }
        return parSujet;
    }

    /** Alertes nouvelles lisibles sous ces permissions, de la plus grave à la moins grave. */
    private List<Alerte> nouvelles(LocataireId locataire, PermissionsEffectivesVue permissions) {
        return abonnes.sous(permissions, () -> calcul.lecture().lire(() -> calcul.alertes().alertes(locataire, Optional.empty())))
                .alertes().stream().filter(vue -> vue.etat() == EtatAlerte.NOUVELLE).map(AlerteVue::alerte).toList();
    }

    /** Alertes couvertes par l'un des abonnements du destinataire et pas encore avisées, une fois par clé. */
    private List<AvisAlerte> avisDe(LocataireId locataire, Map.Entry<String, List<AbonnementAlertes>> destinataire, List<Alerte> nouvelles,
                                    Instant le) {
        String sujet = destinataire.getKey();
        List<AbonnementAlertes> siens = destinataire.getValue();
        List<Alerte> couvertes = nouvelles.stream().filter(alerte -> siens.stream().anyMatch(abonnement -> abonnement.couvre(alerte)))
                .toList();
        if (couvertes.isEmpty()) {
            return List.of();
        }
        Set<String> dejaVues = new HashSet<>(emission.lecture().avisees(locataire, sujet,
                couvertes.stream().map(Alerte::cle).collect(Collectors.toSet())));
        return couvertes.stream().filter(alerte -> dejaVues.add(alerte.cle())).limit(AVIS_PAR_DESTINATAIRE)
                .map(alerte -> AvisAlerte.emettre(emission.services().identifiants().nouveau(), sujet, alerte, le)).toList();
    }
}
