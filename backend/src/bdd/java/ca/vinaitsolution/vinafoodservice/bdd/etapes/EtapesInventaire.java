package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import io.cucumber.java.fr.Étantdonné;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Inventaire (VF-11 ; EF-31 à EF-35). Jeu : {@code inventaire.json}. Aucune route publique ne crée une entrée : la réception
 * (VF-09) la publiera par un événement. L'étape passe donc par le point d'entrée applicatif que l'abonné appellera, comme le
 * prévoit le principe 6 du README.
 */
public class EtapesInventaire {

    private final Monde monde;
    private final EnregistrerMouvementGestionnaire entrees;
    private final Horloge horloge;

    public EtapesInventaire(Monde monde, EnregistrerMouvementGestionnaire entrees, Horloge horloge) {
        this.monde = monde;
        this.entrees = entrees;
        this.horloge = horloge;
    }

    /** {@code quantiteEtUnite} : « 36 kg », la quantité puis le nom retenu de l'unité. */
    @Étantdonné("la réception de {texte} de {texte} à {texte} $ l'unité au {texte}")
    public void reception(String quantiteEtUnite, String denree, String cout, String site) {
        String quantite = quantiteEtUnite.split(" ")[0];
        String unite = quantiteEtUnite.split(" ")[1];
        QuantiteSaisie saisie = new QuantiteSaisie(Optional.of(new BigDecimal(quantite)),
                Optional.of(new UniteId(UUID.fromString(monde.identifiant(unite)))));
        Optional<?> ecrit = entrees.traiter(new EnregistrerMouvementCommande(new LocataireId(monde.locataire()),
                new SiteId(UUID.fromString(monde.identifiant(site))), new EnregistrerMouvementCommande.Mouvement(
                        new DenreeId(UUID.fromString(monde.identifiant(denree))), NatureMouvement.ENTREE, saisie,
                        Optional.of(new BigDecimal(cout))),
                new EnregistrerMouvementCommande.Provenance(new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID()),
                        new Acteur("reception-bdd"), horloge.maintenant().minus(1, ChronoUnit.HOURS))));
        assertThat(ecrit).as("réception de %s %s de %s", quantite, unite, denree).isPresent();
    }
}
