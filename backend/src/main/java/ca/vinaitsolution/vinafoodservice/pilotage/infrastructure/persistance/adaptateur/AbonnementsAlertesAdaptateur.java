package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureAbonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.AbonnementsAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AbonnementAlerteJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Abonnements aux alertes (VF-50) : une ligne par cible ; remplacer, c'est effacer les cibles de l'abonné puis insérer les nouvelles
 * dans la même transaction. Un type que le logiciel ne connaît plus est ignoré à la lecture.
 */
@Repository
public class AbonnementsAlertesAdaptateur implements AbonnementsAlertesRepository {

    private final AbonnementsAlertesDepot depot;
    private final EntityManager entites;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    public AbonnementsAlertesAdaptateur(AbonnementsAlertesDepot depot, EntityManager entites, GenerateurIdentifiant identifiants,
                                        PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public AbonnementAlertes charger(LocataireId locataire, Abonne abonne) {
        portee.appliquer(locataire);
        return new AbonnementAlertes(locataire, abonne, depot.findByLocataireIdAndAbonneNatureAndAbonne(locataire.valeur(),
                abonne.nature().name(), abonne.reference()).stream().flatMap(ligne -> cible(ligne).stream()).toList());
    }

    @Override
    @Transactional
    public void remplacer(AbonnementAlertes abonnement, Acteur auteur, Instant le) {
        portee.appliquer(abonnement.locataire());
        UUID locataire = abonnement.locataire().valeur();
        Abonne abonne = abonnement.abonne();
        depot.effacer(locataire, abonne.nature().name(), abonne.reference());
        abonnement.cibles().forEach(cible -> entites.persist(new AbonnementAlerteJpa(
                new AbonnementAlerteJpa.Cle(locataire, identifiants.nouveau()),
                new AbonnementAlerteJpa.Abonne(abonne.nature().name(), abonne.reference()),
                new AbonnementAlerteJpa.Cible(cible.site().orElse(null), cible.type().name()),
                new AbonnementAlerteJpa.Trace(auteur.sujet(), le))));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AbonnementAlertes> tous(LocataireId locataire) {
        portee.appliquer(locataire);
        Map<Abonne, List<CibleAbonnement>> parAbonne = depot.tous(locataire.valeur(), Limit.of(CIBLES_LUES_MAX)).stream()
                .flatMap(ligne -> cible(ligne).map(cible -> Map.entry(abonne(ligne), cible)).stream())
                .collect(Collectors.groupingBy(Map.Entry::getKey, LinkedHashMap::new,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
        return parAbonne.entrySet().stream().map(entree -> new AbonnementAlertes(locataire, entree.getKey(), entree.getValue())).toList();
    }

    private static Abonne abonne(AbonnementAlerteJpa ligne) {
        return new Abonne(NatureAbonne.valueOf(ligne.abonneNature()), ligne.abonne());
    }

    private static Optional<CibleAbonnement> cible(AbonnementAlerteJpa ligne) {
        return TypeAlerte.parNom(ligne.type()).map(type -> new CibleAbonnement(Optional.ofNullable(ligne.siteId()), type));
    }
}
