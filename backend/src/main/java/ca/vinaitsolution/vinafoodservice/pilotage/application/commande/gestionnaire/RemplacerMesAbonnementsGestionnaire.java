package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AbonnementsValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SiteAbonnableVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Remplace mon abonnement aux alertes (VF-50, ADR 0178) : je ne suis que les types dont je lis la source sur le site visé, ou sur
 * l'un de mes sites pour une cible « tous mes sites » ; un site hors de ma portée rend 404. L'abonné est le sujet du jeton.
 */
public class RemplacerMesAbonnementsGestionnaire {

    private final CalculAlertes calcul;
    private final AbonnementsAlertesRepository abonnements;
    private final Horloge horloge;

    public RemplacerMesAbonnementsGestionnaire(CalculAlertes calcul, AbonnementsAlertesRepository abonnements, Horloge horloge) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
        this.abonnements = Objects.requireNonNull(abonnements, "abonnements");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si un site n'est pas lisible
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           par cible
     */
    public void traiter(RemplacerMesAbonnementsCommande commande) {
        List<CibleAbonnement> cibles = AbonnementsValidation.cibles(commande.cibles(), admis(calcul.lisibilite(commande.locataire())));
        abonnements.remplacer(new AbonnementAlertes(commande.locataire(), Abonne.utilisateur(commande.auteur()), cibles),
                commande.auteur(), horloge.maintenant());
    }

    private static AbonnementsValidation.Admis admis(List<SiteAbonnableVue> sites) {
        Map<UUID, Set<TypeAlerte>> parSite = sites.stream().collect(Collectors.toMap(SiteAbonnableVue::id, site -> Set.copyOf(site.types())));
        Set<TypeAlerte> partout = EnumSet.noneOf(TypeAlerte.class);
        parSite.values().forEach(partout::addAll);
        return new AbonnementsValidation.Admis(parSite, partout);
    }
}
