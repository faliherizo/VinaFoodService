variable "region" {
  type    = string
  default = "ca-west-1"
  validation {
    # ENF-02 : aucune donnée hors du Canada ; la région principale (ca-central-1) est celle que la bascule remplace.
    condition     = var.region == "ca-west-1"
    error_message = "La bascule se fait vers la région de relève canadienne ca-west-1."
  }
}

variable "organisme" {
  type        = string
  description = "Même valeur que la racine principale : les noms des ressources de veille en dépendent"
  validation {
    condition     = can(regex("^[a-z0-9-]{3,30}$", var.organisme))
    error_message = "Minuscules, chiffres et tirets, 3 à 30 caractères."
  }
}

variable "environnement" {
  type = string
  validation {
    condition     = contains(["recette", "production"], var.environnement)
    error_message = "recette ou production."
  }
}

variable "nombre_zones" {
  type    = number
  default = 2
  validation {
    condition     = var.nombre_zones >= 2 && var.nombre_zones <= 3
    error_message = "Deux zones au moins, comme en production."
  }
}

variable "domaine" {
  type        = string
  description = "Nom d'hôte servi : le CNAME du client bascule vers la sortie adresse_web"
}

variable "certificat_arn" {
  type        = string
  description = "Certificat ACM nominatif du domaine, émis dans la région de relève (un certificat ACM est régional)"
  validation {
    condition     = startswith(var.certificat_arn, "arn:aws:acm:ca-west-1:")
    error_message = "Le certificat du répartiteur de relève doit être émis dans ca-west-1."
  }
}

# Mêmes images que la racine principale, par empreinte (ADR 0200) : signature vérifiée avant la bascule.
variable "image_api" {
  type        = string
  description = "Image de l'API, par empreinte : <registre>/<nom>@sha256:<64 hexadécimaux>"
  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9._/:-]*@sha256:[0-9a-f]{64}$", var.image_api))
    error_message = "L'image de l'API se désigne par empreinte (…@sha256:<64 hexadécimaux>), signature vérifiée avant le déploiement (ADR 0200)."
  }
}

variable "image_web" {
  type        = string
  description = "Image du client web (cible production), par empreinte : <registre>/<nom>@sha256:<64 hexadécimaux>"
  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9._/:-]*@sha256:[0-9a-f]{64}$", var.image_web))
    error_message = "L'image du client web se désigne par empreinte (…@sha256:<64 hexadécimaux>), signature vérifiée avant le déploiement (ADR 0200)."
  }
}

variable "api" {
  type    = object({ instances = number, vcpu = number, memoire = number })
  default = { instances = 2, vcpu = 2048, memoire = 4096 }
}

variable "web" {
  type    = object({ instances = number, vcpu = number, memoire = number })
  default = { instances = 2, vcpu = 256, memoire = 512 }
}

variable "oidc_emetteur" {
  type = string
}

variable "oidc_cles" {
  type = string
}

variable "cidr_annuaires" {
  type        = list(string)
  description = "Mêmes réseaux d'annuaire qu'en production ; le tunnel IPsec de relève doit les joindre (plan-de-releve.md)"
  default     = []
  validation {
    condition = alltrue([for cidr in var.cidr_annuaires :
    can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/(1[6-9]|2[0-9]|3[0-2])$", cidr)) && try(cidrsubnet(cidr, 0, 0) == cidr, false)])
    error_message = "Chaque réseau d'annuaire doit être un bloc IPv4 valide d'un /16 au plus, écrit par son adresse de réseau."
  }
}

variable "limite_connexion_locale" {
  type        = number
  description = "Identique à la production (ADR 0044)"
  default     = 1000
  validation {
    condition     = var.limite_connexion_locale >= 10 && var.limite_connexion_locale < 2000
    error_message = "La limite de la connexion locale doit être d'au moins 10 et plus stricte que la limite générale (2000)."
  }
}

variable "cidr_sorties_etablissement" {
  type        = list(string)
  description = "Identique à la production (ADR 0044)"
  default     = []
  validation {
    condition = alltrue([for cidr in var.cidr_sorties_etablissement :
      can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/(2[4-9]|3[0-2])$", cidr)) && try(cidrsubnet(cidr, 0, 0) == cidr, false)
    && !startswith(cidr, "0.0.0.0/")])
    error_message = "Chaque sortie de l'établissement doit être un bloc IPv4 valide d'un /24 au plus, écrit par son adresse de réseau."
  }
}

variable "limite_sorties_etablissement" {
  type        = number
  description = "Identique à la production (ADR 0044)"
  default     = 10000
  validation {
    condition     = var.limite_sorties_etablissement > 2000 && var.limite_sorties_etablissement <= 50000
    error_message = "La limite des sorties de l'établissement doit dépasser la limite générale (2000) et rester bornée (50000 au plus)."
  }
}

variable "limite_scim" {
  type        = number
  description = "Identique à la production (VF-26)"
  default     = 1000
  validation {
    condition     = var.limite_scim >= 100 && var.limite_scim < 2000
    error_message = "La limite du point SCIM doit être d'au moins 100 et plus stricte que la limite générale (2000)."
  }
}
