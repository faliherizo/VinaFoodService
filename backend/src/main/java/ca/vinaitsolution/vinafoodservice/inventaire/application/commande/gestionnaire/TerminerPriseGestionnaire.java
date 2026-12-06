package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.TerminerPriseCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.AucunComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.EcartsAConfirmer;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Termine une prise (VF-11, CA-9) sous le verrou du site : les écarts au théorique sont figés, et chaque écart non nul devient un
 * ajustement d'origine {@code PRISE}, valorisé au coût moyen — le théorique repart du compte (EF-33).
 */
public class TerminerPriseGestionnaire {

    private final ContexteInventaire contexte;
    private final PriseInventaireRepository prises;
    private final DenreesInventaire denrees;
    private final EnvironnementEcriture environnement;

    public TerminerPriseGestionnaire(ContexteInventaire contexte, PriseInventaireRepository prises, DenreesInventaire denrees,
                                     EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.prises = prises;
        this.denrees = denrees;
        this.environnement = environnement;
    }

    /**
     * @throws PriseIntrouvable si la prise est inconnue, d'un autre tenant ou d'un site hors de la portée de {@code inventaire.ecrire}
     * @throws PriseTerminee    si elle l'est déjà
     * @throws AucunComptage    si aucune ligne n'est comptée
     * @throws EcartsAConfirmer si un compte hors seuil n'est pas confirmé
     */
    public PriseId traiter(TerminerPriseCommande commande) {
        PriseInventaire prise = prises.charger(commande.locataire(), commande.prise())
                .filter(trouvee -> contexte.autorise(trouvee.entete().site(), PermissionInventaire.ECRIRE))
                .orElseThrow(PriseIntrouvable::new);
        return environnement.serialisation().sousVerrou(commande.locataire(), prise.entete().site(), () -> {
            PriseInventaire courante = prises.charger(commande.locataire(), commande.prise()).orElseThrow(PriseIntrouvable::new);
            Map<DenreeId, Position> positions = environnement.ecriture().positions(commande.locataire(), prise.entete().site());
            Instant le = environnement.horloge().maintenant();
            PriseInventaire terminee = courante.terminer(le);
            ajuster(terminee, new Ecriture(commande.locataire(), prise.entete().site(), commande.auteur(), le), positions);
            prises.enregistrerTerminaison(terminee);
            return terminee.id();
        });
    }

    private void ajuster(PriseInventaire terminee, Ecriture ecriture, Map<DenreeId, Position> positions) {
        Map<DenreeId, BigDecimal> ecarts = terminee.regularisations();
        if (ecarts.isEmpty()) {
            return;
        }
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(ecriture.locataire(), ecarts.keySet());
        DemandeMouvement.Justification origine = DemandeMouvement.Justification.parOrigine(
                new OrigineMouvement(TypeOrigine.PRISE, terminee.id().valeur()));
        ecarts.forEach((denree, ecart) -> environnement.ecriture().ajouter(ecriture, new DemandeMouvement(denree,
                NatureMouvement.AJUSTEMENT, ecart, unitePrincipale(connues, denree), Optional.empty(), origine),
                positions.getOrDefault(denree, Position.VIDE)));
    }

    /** Une denrée que le catalogue ne rend plus ne peut être ajustée dans son unité : refus nommé plutôt qu'une erreur interne. */
    private static UniteId unitePrincipale(Map<DenreeId, DenreeInventaireVue> connues, DenreeId denree) {
        return Optional.ofNullable(connues.get(denree)).map(connue -> connue.conversions().unitePrincipale())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("denreeId", AjustementValidation.DENREE_INCONNUE));
    }
}
