package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Réseau interne admis pour les fournisseurs d'identité : bac à sable local seulement, faux par défaut (SSRF, ADR 0036). */
@ConfigurationProperties("vinafood.securite.fournisseurs")
public record ProprietesFournisseurs(boolean reseauInterneAdmis) {
}
