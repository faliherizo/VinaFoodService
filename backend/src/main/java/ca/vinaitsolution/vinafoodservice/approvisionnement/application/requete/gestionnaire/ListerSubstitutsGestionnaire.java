package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerSubstitutsRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CommandesARecevoir;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SubstitutVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Articles du fournisseur d'une commande à recevoir qui peuvent être livrés à la place d'un article (VF-91, EF-41) : les denrées du
 * catalogue dont le nom ou le code contient le texte (de {@value #RECHERCHE_MINIMALE} à {@value #RECHERCHE_MAXIMALE} caractères, au plus
 * {@value DenreesSubstituables#PROPOSITIONS_MAX} denrées), puis leurs offres en vigueur chez ce fournisseur au jour de la livraison
 * (celui du bon de la réception courante, sinon la livraison prévue), triées par denrée puis par code.
 */
public class ListerSubstitutsGestionnaire {

    public static final int RECHERCHE_MINIMALE = 2;
    /** Longueur d'un nom de denrée : une recherche plus longue ne trouve rien et n'est pas envoyée à la base. */
    public static final int RECHERCHE_MAXIMALE = 150;

    private final CommandesARecevoir commandes;
    private final ReceptionLecture receptions;
    private final Catalogue catalogue;

    /** Denrées du catalogue et offres des fournisseurs. */
    public record Catalogue(DenreesSubstituables denrees, OffresFournisseur offres) {
    }

    public ListerSubstitutsGestionnaire(CommandesARecevoir commandes, ReceptionLecture receptions, Catalogue catalogue) {
        this.commandes = commandes;
        this.receptions = receptions;
        this.catalogue = catalogue;
    }

    @ReferentielBorne
    public List<SubstitutVue> traiter(ListerSubstitutsRequete requete) {
        CommandeDetailVue commande = commandes.exiger(requete.locataire(), requete.commande());
        String texte = requete.recherche() == null ? "" : requete.recherche().strip();
        if (texte.length() < RECHERCHE_MINIMALE || texte.length() > RECHERCHE_MAXIMALE) {
            return List.of();
        }
        Map<DenreeId, ConversionsDenree> denrees = catalogue.denrees().rechercher(requete.locataire(), texte);
        LocalDate jour = receptions.reception(requete.locataire(), requete.commande()).map(lue -> lue.bon().livreLe())
                .orElse(commande.commande().livraisonLe());
        Map<DenreeId, List<OffreFournisseur>> offres = catalogue.offres().offres(requete.locataire(),
                new FournisseurId(commande.commande().destination().fournisseurId()), denrees.keySet(), jour);
        return offres.entrySet().stream().flatMap(entree -> entree.getValue().stream()
                        .map(offre -> substitut(offre, denrees.get(entree.getKey()))))
                .sorted(Comparator.comparing(SubstitutVue::denree).thenComparing(SubstitutVue::codeProduit)).toList();
    }

    private static SubstitutVue substitut(OffreFournisseur offre, ConversionsDenree denree) {
        return new SubstitutVue(offre.article().valeur(), offre.denree().valeur(), denree.nom(), denree.unitePrincipale().valeur(),
                offre.conditionnement().codeProduit(), offre.conditionnement().format(), offre.conditionnement().facteur(), offre.prix());
    }
}
