package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.EnregistrerPresenceReelleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.VerificationsPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresenceReelleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Enregistre la présence réelle d'un repas (VF-16, CA-1) ; toutes les erreurs sont rendues ensemble, par champ. Une saisie du
 * même site, jour et type de repas corrige la précédente.
 */
public class EnregistrerPresenceReelleGestionnaire {

    static final String SITE_INCONNU = "prevision.presence.site-inconnu";
    static final String JOUR_REQUIS = "prevision.presence.jour-requis";
    static final String JOUR_FUTUR = "prevision.presence.jour-futur";
    static final String JOUR_ANCIEN = "prevision.presence.jour-trop-ancien";
    static final String TYPE_INCONNU = "prevision.presence.type-repas-inconnu";
    static final int JOURS_EN_ARRIERE = 90;

    private final PresenceReelleRepository presences;
    private final VerificationsPrevision verifications;
    private final Horloge horloge;
    private final GenerateurIdentifiant generateur;

    public EnregistrerPresenceReelleGestionnaire(PresenceReelleRepository presences, VerificationsPrevision verifications,
                                                 Horloge horloge, GenerateurIdentifiant generateur) {
        this.presences = presences;
        this.verifications = verifications;
        this.horloge = horloge;
        this.generateur = generateur;
    }

    @SaisieTracee(nature = "prevision.presence-reelle", objet = {"saisie.siteId", "saisie.jour", "saisie.typeRepasId"},
            site = "saisie.siteId", jour = "saisie.jour", valeur = "saisie.nombre")
    public void traiter(EnregistrerPresenceReelleCommande commande) {
        EnregistrerPresenceReelleCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = verifications.siteAccessible(commande.locataire(), saisie.siteId(),
                PermissionPrevision.SAISIR_PRESENCES);
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        verifierJour(saisie.jour(), erreurs);
        if (!verifications.estEnVigueur(commande.locataire(), TypesPrevision.ROLE_REPAS, saisie.typeRepasId())) {
            erreurs.ajouter("typeRepasId", TYPE_INCONNU);
        }
        Optional<NombrePresences> nombre = erreurs.champ(() -> new NombrePresences(saisie.nombre()));
        erreurs.verifier();
        enregistrer(commande, new PresenceReelle.Repas(site.orElseThrow(), saisie.jour().orElseThrow(),
                new TypeRepasId(saisie.typeRepasId().orElseThrow())), nombre.orElseThrow());
    }

    private void verifierJour(Optional<LocalDate> jour, ErreursValidation erreurs) {
        LocalDate aujourdhui = horloge.aujourdhui();
        if (jour.isEmpty()) {
            erreurs.ajouter("jour", JOUR_REQUIS);
        } else if (jour.get().isAfter(aujourdhui)) {
            erreurs.ajouter("jour", JOUR_FUTUR);
        } else if (jour.get().isBefore(aujourdhui.minusDays(JOURS_EN_ARRIERE))) {
            erreurs.ajouter("jour", JOUR_ANCIEN);
        }
    }

    private void enregistrer(EnregistrerPresenceReelleCommande commande, PresenceReelle.Repas repas, NombrePresences nombre) {
        PresenceReelle.Saisie par = new PresenceReelle.Saisie(commande.auteur(), horloge.maintenant());
        PresenceReelle presence = presences.duRepas(commande.locataire(), repas)
                .map(existante -> existante.corrigee(nombre, par))
                .orElseGet(() -> new PresenceReelle(new PresenceReelleId(generateur.nouveau()), commande.locataire(), repas, nombre,
                        par));
        presences.enregistrer(presence);
    }
}
