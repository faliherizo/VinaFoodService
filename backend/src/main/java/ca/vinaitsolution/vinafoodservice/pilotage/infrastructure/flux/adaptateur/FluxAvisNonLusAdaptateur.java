package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstances;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * Flux du compteur des avis non lus tenus par cette instance (VF-77, ADR 0194). Un avis émis ou lu est signalé à toutes les instances
 * par {@link DiffusionEntreInstances} (tenant et empreinte du sujet, sans nombre : le sujet ne passe pas en clair par la base) ;
 * chaque instance qui tient un flux de cette personne recompte
 * ({@link AvisAlertesLecture#nonLus}, portée du tenant) et le pousse. Au (r)établissement de l'écoute, les signaux perdus sont
 * rattrapés en recomptant tous les flux. Le battement ferme les flux échus et ceux d'un tenant qui n'est plus actif.
 */
public class FluxAvisNonLusAdaptateur implements FluxAvisNonLus, DiffusionEntreInstances.Recepteur {

    /** Canal de la diffusion entre instances ; un message vaut {@code <tenant> <empreinte du sujet>}. */
    public static final String CANAL = "vinafood_avis_non_lus";
    private static final Logger JOURNAL = LoggerFactory.getLogger(FluxAvisNonLusAdaptateur.class);
    private static final char SEPARATEUR = ' ';

    /** Limites de cette instance. */
    public record Limites(int parPersonne, int parInstance) {

        public Limites {
            if (parPersonne < 1 || parInstance < 1) {
                throw new IllegalArgumentException("limites de flux non positives");
            }
        }
    }

    /** Lectures du nombre et du registre, horloge. */
    public record Sources(AvisAlertesLecture avis, RegistreLocataires registre, Horloge horloge) {

        public Sources {
            Objects.requireNonNull(avis, "avis");
            Objects.requireNonNull(registre, "registre");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    /** Personne suivie ; son empreinte est celle du signal qui la désigne. */
    private record Personne(LocataireId locataire, String destinataire, String empreinte) {

        Personne(LocataireId locataire, String destinataire) {
            this(locataire, destinataire, FluxAvisNonLusAdaptateur.empreinte(locataire, destinataire));
        }
    }

    private final Sources sources;
    private final DiffusionEntreInstances diffusion;
    private final Limites limites;
    private final Map<Personne, List<Flux>> flux = new HashMap<>();

    public FluxAvisNonLusAdaptateur(Sources sources, DiffusionEntreInstances diffusion, Limites limites) {
        this.sources = Objects.requireNonNull(sources, "sources");
        this.diffusion = Objects.requireNonNull(diffusion, "diffusion");
        this.limites = Objects.requireNonNull(limites, "limites");
    }

    /** Inscrit cette instance à la diffusion des signaux. */
    public DiffusionEntreInstances.Ecoute ecouter() {
        return diffusion.ecouter(CANAL, this);
    }

    /** Signale à toutes les instances que le nombre de ces destinataires a changé. */
    public void signaler(LocataireId locataire, Set<String> destinataires) {
        destinataires.forEach(destinataire -> diffusion.publier(CANAL,
                locataire.valeur().toString() + SEPARATEUR + empreinte(locataire, destinataire)));
    }

    /**
     * Empreinte du sujet dans un signal : SHA-256 du tenant et du sujet, en Base64 URL sans remplissage. Le tenant sale l'empreinte
     * (une même personne a une empreinte différente dans chaque tenant) ; aucune clé n'est à partager entre les instances.
     */
    public static String empreinte(LocataireId locataire, String destinataire) {
        try {
            byte[] octets = MessageDigest.getInstance("SHA-256")
                    .digest((locataire.valeur() + "\n" + destinataire).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("SHA-256 absent de la plateforme Java", absent);
        }
    }

    @Override
    public Optional<Abonnement> ouvrir(LocataireId locataire, String destinataire, Instant fin, Recepteur recepteur) {
        Personne personne = new Personne(locataire, destinataire);
        Flux ouvert = new Flux(personne, fin, recepteur);
        synchronized (flux) {
            List<Flux> siens = flux.getOrDefault(personne, List.of());
            if (siens.size() >= limites.parPersonne() || total() >= limites.parInstance()) {
                return Optional.empty();
            }
            flux.put(personne, plus(siens, ouvert));
        }
        try {
            ouvert.envoyer(compter(personne));
        } catch (RuntimeException echec) {
            ouvert.fermer();
            throw echec;
        }
        return Optional.of(ouvert);
    }

    @Override
    public void recevoir(String message) {
        int separateur = message.indexOf(SEPARATEUR);
        Optional<LocataireId> locataire = separateur < 0 ? Optional.empty() : locataire(message.substring(0, separateur));
        if (locataire.isEmpty()) {
            JOURNAL.warn("Signal du compteur des avis mal formé, ignoré");
            return;
        }
        designee(locataire.get(), message.substring(separateur + 1)).ifPresent(this::pousser);
    }

    @Override
    public void reprendre() {
        personnes().forEach(this::pousser);
    }

    /** Battement : ferme les flux échus et ceux d'un tenant inactif (un relevé par tenant), puis fait signe aux autres. */
    public void battre() {
        Instant maintenant = sources.horloge().maintenant();
        Map<LocataireId, Boolean> actifs = new HashMap<>();
        for (Flux courant : tous()) {
            boolean actif = actifs.computeIfAbsent(courant.personne.locataire(), sources.registre()::estActif);
            if (!actif || !courant.fin.isAfter(maintenant)) {
                courant.terminer();
            } else {
                courant.battre();
            }
        }
    }

    /** Nombre de flux ouverts sur cette instance. */
    public int ouverts() {
        synchronized (flux) {
            return total();
        }
    }

    private void pousser(Personne personne) {
        List<Flux> siens;
        synchronized (flux) {
            siens = flux.getOrDefault(personne, List.of());
        }
        long nombre = compter(personne);
        siens.forEach(courant -> courant.envoyer(nombre));
    }

    /** Personne suivie ici que le signal désigne ; aucune si personne ne la suit sur cette instance. */
    private Optional<Personne> designee(LocataireId locataire, String empreinte) {
        synchronized (flux) {
            return flux.keySet().stream()
                    .filter(personne -> personne.locataire().equals(locataire) && personne.empreinte().equals(empreinte)).findFirst();
        }
    }

    private long compter(Personne personne) {
        return sources.avis().nonLus(personne.locataire(), personne.destinataire());
    }

    private List<Personne> personnes() {
        synchronized (flux) {
            return List.copyOf(flux.keySet());
        }
    }

    private List<Flux> tous() {
        synchronized (flux) {
            return flux.values().stream().flatMap(List::stream).toList();
        }
    }

    private int total() {
        return flux.values().stream().mapToInt(List::size).sum();
    }

    private void retirer(Flux ferme) {
        synchronized (flux) {
            List<Flux> restants = flux.getOrDefault(ferme.personne, List.of()).stream().filter(courant -> courant != ferme).toList();
            if (restants.isEmpty()) {
                flux.remove(ferme.personne);
            } else {
                flux.put(ferme.personne, restants);
            }
        }
    }

    private static List<Flux> plus(List<Flux> siens, Flux ouvert) {
        return Stream.concat(siens.stream(), Stream.of(ouvert)).toList();
    }

    private static Optional<LocataireId> locataire(String texte) {
        try {
            return Optional.of(new LocataireId(UUID.fromString(texte)));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }

    /** Un flux ouvert ; une exception du récepteur le retire sans bruit (la personne est partie). */
    private final class Flux implements Abonnement {

        private final Personne personne;
        private final Instant fin;
        private final Recepteur recepteur;
        private final AtomicBoolean ferme = new AtomicBoolean();

        private Flux(Personne personne, Instant fin, Recepteur recepteur) {
            this.personne = personne;
            this.fin = fin;
            this.recepteur = recepteur;
        }

        @Override
        public Instant fin() {
            return fin;
        }

        @Override
        public void fermer() {
            if (ferme.compareAndSet(false, true)) {
                retirer(this);
            }
        }

        private void envoyer(long nombre) {
            livrer(() -> recepteur.nonLus(nombre));
        }

        private void battre() {
            livrer(recepteur::battement);
        }

        private void terminer() {
            fermer();
            try {
                recepteur.terminer();
            } catch (RuntimeException dejaParti) {
                JOURNAL.debug("Flux du compteur déjà fermé par le client ({})", dejaParti.getClass().getSimpleName());
            }
        }

        private void livrer(Runnable envoi) {
            if (ferme.get()) {
                return;
            }
            try {
                envoi.run();
            } catch (RuntimeException parti) {
                fermer();
            }
        }
    }
}
