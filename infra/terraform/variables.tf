variable "region" {
  type    = string
  default = "ca-central-1"
  validation {
    condition     = var.region == "ca-central-1"
    error_message = "Les données des clients sont hébergées au Québec (DV-4.2, ENF-02) : seule ca-central-1 est admise."
  }
}

variable "organisme" {
  type        = string
  description = "Organisme desservi (ex. donneur-ordre-demo)"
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

variable "cidr_vpc" {
  type    = string
  default = "10.40.0.0/16"
  validation {
    # Sous-réseaux de /24 (cidrsubnet(…, 8, n)) : les mandataires de confiance de l'API s'en déduisent (ADR 0045).
    condition     = can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/16$", var.cidr_vpc)) && try(cidrsubnet(var.cidr_vpc, 0, 0) == var.cidr_vpc, false)
    error_message = "Le VPC est un /16 sur son adresse de réseau (ex. 10.40.0.0/16)."
  }
}

variable "nombre_zones" {
  type    = number
  default = 2
  validation {
    condition     = var.nombre_zones >= 2 && var.nombre_zones <= 3
    error_message = "Deux zones au moins : la disponibilité exigée (99,9 %, ENF-13) ne survit pas à la perte d'une zone unique."
  }
}

variable "domaine" {
  type        = string
  description = "Nom d'hôte servi (ex. vinafood.donneur-ordre-demo.example)"
}

variable "certificat_arn" {
  type        = string
  description = "Certificat ACM nominatif du domaine (jamais générique)"
}

# Images désignées par empreinte (ADR 0200) : la signature vérifiée par scripts/verifier_images.py porte sur une empreinte ; une
# étiquette pourrait être déplacée entre la vérification et le tirage.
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

variable "base" {
  type    = object({ classe = string, stockage_go = number, stockage_max_go = number })
  default = { classe = "db.m7g.large", stockage_go = 50, stockage_max_go = 200 }
}

variable "retention_sauvegardes_jours" {
  type    = number
  default = 35
}

variable "cidr_annuaires" {
  type        = list(string)
  description = "Réseaux où se trouvent les annuaires LDAPS des organismes, joints par le tunnel IPsec (flux F3, VM-06, ADR 0045) ; hors de ceux-ci, l'API refuse la liaison (SSRF)"
  default     = []
  # Un réseau trop large rendrait le contrôle SSRF décoratif : IPv4, au plus un /16, écrit par son adresse de réseau.
  validation {
    condition = alltrue([for cidr in var.cidr_annuaires :
    can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/(1[6-9]|2[0-9]|3[0-2])$", cidr)) && try(cidrsubnet(cidr, 0, 0) == cidr, false)])
    error_message = "Chaque réseau d'annuaire doit être un bloc IPv4 valide d'un /16 au plus (ex. 10.20.0.0/24), écrit par son adresse de réseau."
  }
}

variable "oidc_emetteur" {
  type        = string
  description = "Émetteur des jetons (fournisseur d'identité de l'établissement)"
}

variable "oidc_cles" {
  type        = string
  description = "URL des clés publiques (JWKS) de l'émetteur"
}

variable "limite_connexion_locale" {
  type = number
  # Changement de quart derrière un NAT non déclaré : environ 200 personnes ouvrent une session en 15 minutes, soit ~3 requêtes chacune
  # (politique, session, une erreur de saisie) sur trois fenêtres de 5 min : ~200 requêtes par fenêtre au pic, ~600 si tout le quart
  # se connecte en 5 min. 1000 garde une marge du simple au double tout en restant moitié moins que la limite générale.
  description = "Requêtes permises par adresse et par 5 minutes sur /api/v1/connexion/locale/* (pare-feu applicatif, VM-02b)"
  default     = 1000
  validation {
    condition     = var.limite_connexion_locale >= 10 && var.limite_connexion_locale < 2000
    error_message = "La limite de la connexion locale doit être d'au moins 10 et plus stricte que la limite générale (2000)."
  }
}

variable "cidr_sorties_etablissement" {
  type        = list(string)
  description = "Adresses de sortie (NAT) du personnel de l'établissement : exemptées de la limite de la connexion locale, soumises à leur propre limite générale (ADR 0044)"
  default     = []
  # Une exemption trop large (0.0.0.0/0, un /8 d'opérateur) retirerait la limite de tout Internet : seules des sorties précises, en
  # IPv4 (ensemble IPV4 du pare-feu), d'un /24 au plus, écrites par leur adresse de réseau, sont admises.
  validation {
    condition = alltrue([for cidr in var.cidr_sorties_etablissement :
      can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/(2[4-9]|3[0-2])$", cidr)) && try(cidrsubnet(cidr, 0, 0) == cidr, false)
    && !startswith(cidr, "0.0.0.0/")])
    error_message = "Chaque sortie de l'établissement doit être un bloc IPv4 valide d'un /24 au plus (ex. 203.0.113.0/28), écrit par son adresse de réseau ; 0.0.0.0/0 est refusé."
  }
}

variable "limite_sorties_etablissement" {
  type = number
  # Une sortie NAT porte tout le personnel d'un site (~200 personnes au changement de quart, chacune chargeant l'application) : la
  # limite générale de 2 000 requêtes / 5 min par adresse la bloquerait. 10 000 couvre ~50 requêtes par personne et par fenêtre.
  description = "Requêtes permises par sortie NAT déclarée et par 5 minutes, toutes routes (remplace pour elles la limite générale, ADR 0044)"
  default     = 10000
  validation {
    condition     = var.limite_sorties_etablissement > 2000 && var.limite_sorties_etablissement <= 50000
    error_message = "La limite des sorties de l'établissement doit dépasser la limite générale (2000) et rester bornée (50000 au plus)."
  }
}

# --- Relève et supervision (VF-33, ADR 0110) ---

variable "region_releve" {
  type        = string
  description = "Région de relève : réplique de la base, copies des sauvegardes et des documents, sonde de disponibilité"
  default     = "ca-west-1"
  # ENF-02 : aucune donnée hors du Canada ; une relève dans la région principale ne survit pas à un sinistre régional (EC-16).
  validation {
    condition     = contains(["ca-central-1", "ca-west-1"], var.region_releve) && var.region_releve != var.region
    error_message = "La région de relève est canadienne (ca-west-1) et distincte de la région principale."
  }
}

variable "releve_inter_regions" {
  type        = bool
  description = "Réplique de la base, des documents, des sauvegardes et des secrets dans la région de relève"
  default     = false
  validation {
    condition     = var.releve_inter_regions || var.environnement != "production"
    error_message = "La production exige la relève inter-régions (ENF-14, EC-16)."
  }
}

variable "cidr_vpc_releve" {
  type        = string
  description = "VPC de la région de relève, disjoint de celui de la production (appairage possible au retour à la normale)"
  default     = "10.41.0.0/16"
  validation {
    condition     = can(regex("^[0-9]{1,3}(\\.[0-9]{1,3}){3}/16$", var.cidr_vpc_releve)) && try(cidrsubnet(var.cidr_vpc_releve, 0, 0) == var.cidr_vpc_releve, false) && var.cidr_vpc_releve != var.cidr_vpc
    error_message = "Le VPC de relève est un /16 sur son adresse de réseau, distinct de celui de la production."
  }
}

variable "destinataires_alertes" {
  type        = list(object({ protocole = string, adresse = string }))
  description = "Destinataires des alertes d'exploitation : astreinte (email, sms) et billetterie (https). Fixés hors dépôt (TF_VAR_ ou fichier non versionné)."
  default     = []
  sensitive   = true
  validation {
    condition = alltrue([for d in var.destinataires_alertes :
      contains(["email", "sms", "https"], d.protocole) && (d.protocole != "https" || startswith(d.adresse, "https://"))
    ])
    error_message = "Protocoles admis : email, sms, https (adresse en https:// seulement)."
  }
}

variable "seuils_supervision" {
  type = object({
    latence_p95_secondes      = number
    connexions_base           = number
    memoire_base_libre_octets = number
    latence_ecriture_secondes = number
    retard_replique_secondes  = number
    saturation_api_pourcent   = number
  })
  description = "Seuils des alarmes ; hypothèses à ajuster avec l'exploitation (docs/exploitation/catalogue-alertes.md)"
  default = {
    # ENF-12 : p95 < 800 ms en écriture, borne haute des opérations courantes.
    latence_p95_secondes      = 0.8
    connexions_base           = 400
    memoire_base_libre_octets = 536870912
    latence_ecriture_secondes = 0.05
    # RPO de 5 min (06_deploiement.md §5) : alerter à 2 min laisse le temps d'agir avant de le dépasser.
    retard_replique_secondes = 120
    saturation_api_pourcent  = 85
  }
  validation {
    condition     = var.seuils_supervision.retard_replique_secondes > 0 && var.seuils_supervision.retard_replique_secondes < 300
    error_message = "Le retard toléré de la réplique doit rester sous le RPO de 5 minutes."
  }
}

variable "limite_scim" {
  type = number
  # Un cycle de provisionnement d'Entra envoie quelques centaines de requêtes (lectures par filtre puis écritures) : 1 000 par 5 minutes
  # couvre un cycle complet d'un tenant moyen tout en restant moitié moins que la limite générale.
  description = "Requêtes permises par adresse et par 5 minutes sur /scim/v2/* (pare-feu applicatif, VF-26)"
  default     = 1000
  validation {
    condition     = var.limite_scim >= 100 && var.limite_scim < 2000
    error_message = "La limite du point SCIM doit être d'au moins 100 et plus stricte que la limite générale (2000)."
  }
}
