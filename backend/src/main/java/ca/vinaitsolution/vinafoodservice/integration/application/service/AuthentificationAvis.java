package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RecevoirAvisCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.SignaturesAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.AvisNonAuthentifie;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Authentification d'un avis entrant, refus par défaut (OWASP API2, ADR 0158) : tenant inscrit et actif, connecteur du fournisseur actif
 * qui reçoit les avis, horodatage à moins de {@link #FENETRE} de l'horloge (anti-rejeu, avec l'idempotence par numéro d'avis) et
 * signature HMAC du secret du connecteur. Le corps n'est lu qu'après. Un seul refus, quel que soit le motif.
 */
public class AuthentificationAvis {

    static final Duration FENETRE = Duration.ofMinutes(5);

    private final RegistreLocataires registre;
    private final ConnecteurRepository connecteurs;
    private final SignaturesAvis signatures;
    private final Horloge horloge;

    public AuthentificationAvis(RegistreLocataires registre, ConnecteurRepository connecteurs, SignaturesAvis signatures, Horloge horloge) {
        this.registre = registre;
        this.connecteurs = connecteurs;
        this.signatures = signatures;
        this.horloge = horloge;
    }

    /** @throws AvisNonAuthentifie à la première condition non remplie */
    public Connecteur authentifier(RecevoirAvisCommande commande) {
        LocataireId locataire = commande.locataire().flatMap(AuthentificationAvis::uuid).map(LocataireId::new)
                .filter(registre::estActif).orElseThrow(AvisNonAuthentifie::new);
        Connecteur connecteur = commande.entetes().fournisseur().flatMap(AuthentificationAvis::uuid)
                .flatMap(fournisseur -> connecteurs.charger(locataire, new FournisseurId(fournisseur)))
                .filter(trouve -> trouve.assure(Capacite.AVIS)).orElseThrow(AvisNonAuthentifie::new);
        String horodatage = commande.entetes().horodatage().filter(this::estRecent).orElseThrow(AvisNonAuthentifie::new);
        String signature = commande.entetes().signature().orElseThrow(AvisNonAuthentifie::new);
        if (!signatures.estAuthentique(connecteur, horodatage, signature, commande.corps())) {
            throw new AvisNonAuthentifie();
        }
        return connecteur;
    }

    private boolean estRecent(String horodatage) {
        if (!horodatage.matches("\\d{1,12}")) {
            return false;
        }
        Instant emis = Instant.ofEpochSecond(Long.parseLong(horodatage));
        return Duration.between(emis, horloge.maintenant()).abs().compareTo(FENETRE) <= 0;
    }

    private static Optional<UUID> uuid(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
