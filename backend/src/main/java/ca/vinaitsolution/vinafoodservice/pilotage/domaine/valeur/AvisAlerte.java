package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Avis d'une alerte nouvelle à un abonné, dans l'application (VF-50, ADR 0178) : le destinataire (sujet), la clé de l'alerte, son
 * type et son site, l'instant d'émission et celui de la lecture. Ni facteur, ni objet, ni donnée personnelle : l'avis mène à la
 * liste des alertes filtrée, qui applique la portée du lecteur.
 */
public record AvisAlerte(UUID id, String destinataire, Objet objet, Instant emisLe, Optional<Instant> luLe) {

    /** Écran des alertes. */
    static final String ECRAN = "/alertes";

    /** Alerte avisée : clé stable, type et site. */
    public record Objet(String cle, TypeAlerte type, UUID site) {

        public Objet {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(site, "site");
        }
    }

    public AvisAlerte {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(destinataire, "destinataire");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(emisLe, "emisLe");
        Objects.requireNonNull(luLe, "luLe");
    }

    /** Avis non lu de cette alerte à ce destinataire. */
    public static AvisAlerte emettre(UUID id, String destinataire, Alerte alerte, Instant le) {
        return new AvisAlerte(id, destinataire, new Objet(alerte.cle(), alerte.type(), alerte.siteId()), le, Optional.empty());
    }

    /** Avis lu à cet instant ; un avis déjà lu garde sa première lecture. */
    public AvisAlerte lu(Instant le) {
        return estLu() ? this : new AvisAlerte(id, destinataire, objet, emisLe, Optional.of(le));
    }

    public boolean estLu() {
        return luLe.isPresent();
    }

    /** Lien vers la liste des alertes filtrée sur le site et le type de l'alerte. */
    public String lien() {
        return ECRAN + "?site=" + objet.site() + "&type=" + objet.type().name();
    }
}
