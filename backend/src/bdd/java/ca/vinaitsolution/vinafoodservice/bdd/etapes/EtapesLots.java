package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import io.cucumber.java.fr.Étantdonné;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lots et péremption (VF-12, EF-34). Jeu : {@code lots-congelation.json}. Aucune route publique ne reçoit une livraison : la
 * réception (VF-10) passera la péremption et le numéro du lot au point d'entrée applicatif des mouvements, que l'étape appelle
 * comme le prévoit le principe 6 du README.
 */
public class EtapesLots {

    private final Monde monde;
    private final EnregistrerMouvementGestionnaire entrees;
    private final Horloge horloge;

    public EtapesLots(Monde monde, EnregistrerMouvementGestionnaire entrees, Horloge horloge) {
        this.monde = monde;
        this.entrees = entrees;
        this.horloge = horloge;
    }

    /**
     * {@code reception} : « 10 kg de poulet », la quantité, le nom retenu de l'unité puis celui de la denrée ; {@code jours} : la
     * péremption, en jours civils de la plateforme après aujourd'hui.
     */
    @Étantdonné("la réception en lot {texte} de {texte} au {texte}, périmant dans {texte} jours")
    public void receptionEnLot(String numero, String reception, String site, String jours) {
        String[] parties = reception.split(" ", 4);
        String denree = parties[3];
        QuantiteSaisie saisie = new QuantiteSaisie(Optional.of(new BigDecimal(parties[0])),
                Optional.of(new UniteId(UUID.fromString(monde.identifiant(parties[1])))));
        LocalDate peremption = LocalDate.parse(monde.remplir("${aujourdhui+" + jours + "}"));
        CaracteristiquesLot lot = new CaracteristiquesLot(Optional.of(peremption), Optional.of(numero), Optional.empty());
        Optional<?> ecrit = entrees.traiter(new EnregistrerMouvementCommande(new LocataireId(monde.locataire()),
                new SiteId(UUID.fromString(monde.identifiant(site))), new EnregistrerMouvementCommande.Mouvement(
                        new DenreeId(UUID.fromString(monde.identifiant(denree))), NatureMouvement.ENTREE, saisie,
                        Optional.of(new BigDecimal("5.00")), Optional.of(lot)),
                new EnregistrerMouvementCommande.Provenance(new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID()),
                        new Acteur("reception-bdd"), horloge.maintenant().minus(1, ChronoUnit.HOURS))));
        assertThat(ecrit).as("réception du lot %s", numero).isPresent();
    }
}
