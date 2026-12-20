package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import io.cucumber.java.fr.Étantdonné;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Avis de livraison annoncé par le fournisseur (VF-53, EF-41). Le système du fournisseur signe ses avis du secret de son connecteur,
 * lié à un tenant fixe dans l'essai d'intégration (`EchangesFournisseursControllerTest`, qui éprouve la route signée) : ici, l'avis
 * reçu est posé par le dépôt du module integration, comme le prévoit le principe 6 du README.
 */
public class EtapesAvisLivraison {

    private final Monde monde;
    private final CommandeLecture commandes;
    private final AvisLivraisonRepository avis;
    private final Horloge horloge;

    public EtapesAvisLivraison(Monde monde, CommandeLecture commandes, AvisLivraisonRepository avis, Horloge horloge) {
        this.monde = monde;
        this.commandes = commandes;
        this.avis = avis;
        this.horloge = horloge;
    }

    private String commande;
    private String numero;

    /** {@code commande} : nom retenu de la commande envoyée ; l'avis est enregistré à l'annonce de sa ligne. */
    @Étantdonné("le fournisseur rédige l'avis {texte} de la {texte}")
    public void redige(String numeroAvis, String commandeEnvoyee) {
        this.numero = numeroAvis;
        this.commande = commandeEnvoyee;
    }

    /** {@code jours} : péremption en jours civils après aujourd'hui. */
    @Étantdonné("l'avis annonce {texte} de l'article {texte}, lot {texte}, périmant dans {texte} jours")
    public void annonce(String quantite, String code, String lot, String jours) {
        LocataireId locataire = new LocataireId(monde.locataire());
        CommandeVue envoyee = commandes.commande(locataire, new CommandeId(UUID.fromString(monde.identifiant(commande))))
                .orElseThrow().commande();
        LigneAvis ligne = new LigneAvis(new CodeProduit(code), new BigDecimal(quantite), Optional.empty(), new LigneAvis.Tracabilite(
                Optional.of(new NumeroLotAnnonce(lot)), Optional.of(LocalDate.parse(monde.remplir("${aujourdhui+" + jours + "}")))));
        boolean ajoute = avis.ajouter(new AvisLivraison(new AvisLivraisonId(UUID.randomUUID()), locataire, new AvisLivraison.Rattachement(
                new FournisseurId(envoyee.destination().fournisseurId()), envoyee.id(), envoyee.destination().siteId()),
                new ContenuAvis(new NumeroAvis(numero), envoyee.numero(), Optional.of(envoyee.livraisonLe()), List.of(ligne)),
                horloge.maintenant()));
        assertThat(ajoute).as("avis %s", numero).isTrue();
    }
}
