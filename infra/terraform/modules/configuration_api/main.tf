/**
 * Configuration de l'API (variables non secrètes et références aux secrets), partagée par la racine de production et la racine
 * de bascule (VF-33, ADR 0110) : une variable ajoutée ici l'est dans les deux régions, la relève ne peut pas dériver.
 * Module sans ressource ni fournisseur : il ne fait que calculer.
 */
terraform {
  required_version = ">= 1.9"
}

variable "point_de_terminaison_base" {
  type        = string
  description = "Hôte:port de PostgreSQL (instance principale ou réplique promue)"
}

variable "domaine" {
  type = string
}

variable "oidc_emetteur" {
  type = string
}

variable "oidc_cles" {
  type = string
}

variable "cidr_annuaires" {
  type = list(string)
}

variable "cidr_vpc" {
  type = string
}

variable "nombre_zones" {
  type = number
}

variable "seau_documents" {
  type        = string
  description = "Seau des documents de la région où l'API s'exécute ; les photographies de recette y vont sous photos/ (ADR 0117)"
}

variable "region" {
  type = string
}

variable "prefixe_secrets_echanges" {
  type        = string
  description = "Préfixe des noms des secrets des connecteurs dans Secrets Manager, sans barre finale (VF-61, ADR 0188)"
  validation {
    condition     = can(regex("^[A-Za-z0-9/_+=.@-]+[^/]$", var.prefixe_secrets_echanges))
    error_message = "Le préfixe des secrets des connecteurs ne finit pas par une barre oblique."
  }
}

variable "secrets" {
  type = object({
    db_application           = string
    proprietaire             = string
    chiffrement              = string
    session_locale           = string
    annuaire_comptes_service = string
  })
  description = "ARN des secrets dans la région où l'API s'exécute"
}

locals {
  # Seuls le répartiteur (sous-réseaux publics) et le client web (sous-réseaux applicatifs) sont des mandataires dont l'API croit
  # X-Forwarded-For (RemoteIpValve) : un poste du réseau privé de l'établissement (tunnel) ne peut pas usurper une plage interne et
  # échapper au second facteur (ADR 0045). Expression régulière de Tomcat, une alternative par sous-réseau /24.
  mandataires_internes = join("|", [for i in concat(range(var.nombre_zones), [for z in range(var.nombre_zones) : 10 + z]) :
  format("%s[.][0-9]+", replace(trimsuffix(cidrsubnet(var.cidr_vpc, 8, i), ".0/24"), ".", "[.]"))])
}

output "mandataires_internes" {
  value = local.mandataires_internes
}

# Valeurs non secrètes seulement : un mot de passe ou une clé passe par « secrets » (essais tests/invariants).
output "environnement" {
  value = [
    { name = "VINAFOOD_DB_URL", value = "jdbc:postgresql://${var.point_de_terminaison_base}/vinafood?sslmode=verify-full" },
    { name = "VINAFOOD_DB_UTILISATEUR", value = "vinafood_application" },
    { name = "VINAFOOD_DB_PROPRIETAIRE", value = "vinafood_proprietaire" },
    { name = "VINAFOOD_ADRESSE_APPLICATION", value = "https://${var.domaine}" },
    { name = "VINAFOOD_OIDC_EMETTEURS", value = var.oidc_emetteur },
    { name = "VINAFOOD_OIDC_CLES", value = var.oidc_cles },
    # VM-06 (ADR 0045) : seuls réseaux où l'API joint un annuaire LDAPS (destinations du tunnel IPsec, flux F3 ; SSRF).
    { name = "VINAFOOD_ANNUAIRE_RESEAUX_PERMIS", value = join(",", var.cidr_annuaires) },
    { name = "VINAFOOD_MANDATAIRES_INTERNES", value = local.mandataires_internes },
    # VM-06b (ADR 0058) : réseau privé de la plateforme ; l'API refuse de démarrer si un réseau d'annuaire le recouvre (SSRF).
    { name = "VINAFOOD_RESEAU_PLATEFORME", value = var.cidr_vpc },
    # VF-04b (ADR 0117) : photographies de recette au stockage objet de la région, sous photos/{tenant}/.
    { name = "VINAFOOD_PHOTOS_STOCKAGE", value = "objet" },
    { name = "VINAFOOD_PHOTOS_SEAU", value = var.seau_documents },
    { name = "VINAFOOD_PHOTOS_REGION", value = var.region },
    # VF-61 (ADR 0188) : secrets des connecteurs lus à chaud dans Secrets Manager (rotation sans redémarrage), sous ce préfixe.
    { name = "VINAFOOD_ECHANGES_COFFRE", value = "aws" },
    { name = "VINAFOOD_ECHANGES_COFFRE_PREFIXE", value = var.prefixe_secrets_echanges },
    { name = "VINAFOOD_ECHANGES_COFFRE_REGION", value = var.region },
  ]
}

# Secrets lus dans le coffre au démarrage de la tâche (jamais dans la définition de tâche en clair).
output "secrets" {
  value = [
    { name = "VINAFOOD_DB_MOT_DE_PASSE", valueFrom = var.secrets.db_application },
    { name = "VINAFOOD_DB_PROPRIETAIRE_MOT_DE_PASSE", valueFrom = "${var.secrets.proprietaire}:password::" },
    { name = "VINAFOOD_CHIFFREMENT_CLE_MAITRESSE", valueFrom = "${var.secrets.chiffrement}:cle_maitresse::" },
    { name = "VINAFOOD_CHIFFREMENT_CLE_EMPREINTE", valueFrom = "${var.secrets.chiffrement}:cle_empreinte::" },
    { name = "VINAFOOD_SESSION_LOCALE_CLE_PRIVEE", valueFrom = var.secrets.session_locale },
    { name = "VINAFOOD_SECOND_FACTEUR_CLE", valueFrom = "${var.secrets.chiffrement}:cle_second_facteur::" },
    { name = "VINAFOOD_ANNUAIRE_COMPTES_SERVICE", valueFrom = var.secrets.annuaire_comptes_service },
  ]
}
