# ADR 0044 — Connexion locale derrière le NAT des établissements, durée absolue de session, garde de démarrage

- **Statut :** Accepté · **Date :** 2026-11-27 · **Complète :** [ADR 0039](0039-session-locale-signee-par-la-plateforme.md) ·
  **Story :** [VM-02b](../stories/VM-02b.md)

## Contexte
L'ADR 0039 a fixé la session locale (RS256, génération, Argon2id) et des quotas par **origine réseau**. La revue de sécurité de
VM-02 et celle de VM-02b ont relevé quatre points que l'ADR 0039 ne tranchait pas :

1. **NAT des établissements.** Un établissement client fait sortir tout son personnel par une ou quelques adresses. Au changement de quart, ~200
   personnes ouvrent une session en quelques minutes depuis la même adresse : 30 demandes par minute et par origine (ADR 0039) et
   100 requêtes par 5 min au pare-feu applicatif bloqueraient un site entier, et la limite générale du pare-feu (2 000 requêtes /
   5 min / adresse, toutes routes) le bloquerait dès que chacun charge l'application.
2. **Pulvérisation (ASVS V2.2.1).** Compter par couple (origine, identifiant) seulement retirerait toute borne par origine : une
   adresse qui essaie un mot de passe sur des milliers d'identifiants ou de codes d'organisation aléatoires épuiserait les permis
   Argon2id (503 pour tous).
3. **Durée absolue (ASVS V3.3.2).** Un renouvellement après activité prolongeait sans fin une session locale.
4. **Données de démonstration.** Un contexte Liquibase `demo` (comptes et mot de passe publics) ou vide (= tous) pouvait être
   appliqué en production par une simple variable d'environnement.

## Décision

### Débit des routes anonymes (API4:2023, ASVS V2.2.1)
Chaque demande anonyme est comptée, en mémoire à plafond dur (100 000 clés, éviction de la moins récente, un seul verrou), par :

| Clé | Quota par défaut | Rôle |
|---|---:|---|
| (origine, identifiant) — routes qui visent un compte | 10 / min | Isole l'acharnement d'une personne sans bloquer ses collègues |
| origine — **toutes** les routes | 300 / min | Borne une pulvérisation depuis une adresse (identifiants ou organisations variés) |
| organisation | 3 000 / min | Borne une attaque répartie sur un tenant |

Le code d'organisation est validé **avant** tout comptage et tout hachage : un code mal formé est refusé en 400, sans coût.
300 / min par origine laisse ~150 connexions par minute à un établissement (politique puis session) : un quart de 200 personnes
arrivant sur plus de 80 secondes passe sans refus (plan JMeter `vm02b-quart`, montée de 5 min). Les trois quotas sont paramétrables
(`VINAFOOD_CONNEXION_LOCALE_*`).

### Pare-feu applicatif (Terraform `repartiteurs.tf`)
- Règle 35 `limite-connexion-locale` : `var.limite_connexion_locale` (1 000 par défaut) requêtes / 5 min / adresse sur
  `/api/v1/connexion/locale/*`, **sauf** pour les sorties déclarées.
- Règle 38 `limite-sorties-etablissement` : `var.limite_sorties_etablissement` (10 000 par défaut, de 2 001 à 50 000) requêtes /
  5 min par adresse, toutes routes, **pour les seules** sorties déclarées.
- Règle 40 `limite-par-adresse` : 2 000 requêtes / 5 min par adresse, toutes routes, **pour le reste d'Internet** (sorties déclarées
  exclues par `not_statement`).
- Sorties déclarées : `var.cidr_sorties_etablissement`, ensemble IP `sorties-etablissement`, validées : IPv4, adresse de réseau,
  /24 au plus, jamais `0.0.0.0/0`. Les quotas applicatifs (dont 300 / min par origine) s'appliquent aussi à ces adresses.
- Le répartiteur ajoute l'adresse du client à `X-Forwarded-For` (`xff_header_processing_mode = "append"`), lue par l'API.

### Durée absolue de session (ASVS V3.3.2)
Le jeton porte `auth_time`, reconduit tel quel au renouvellement. Le décodeur refuse une session au-delà de la durée de la
plateforme (`vinafood.securite.session-locale.duree`, 8 h), lue sur l'`Horloge` injectée. Le tenant peut la resserrer (60 à
1 440 minutes, `parametres_session.duree_absolue_minutes`) : l'échéance du jeton et le renouvellement en tiennent compte.

`POST /api/v1/acces/session` distingue l'absence de la valeur nulle : `dureeAbsolueMinutes` **absent** conserve la durée du tenant,
`null` **explicite** s'en remet à la plateforme, un nombre la fixe. Un record Jackson confondant les deux, le corps est lu comme un
arbre. L'écran d'administration envoie toujours les deux champs.

### Garde de démarrage
Hors des profils `local` et `perf`, l'API refuse de démarrer, avant tout bean ordinaire donc avant Liquibase, si
`spring.liquibase.contexts` n'est pas une liste de contextes de la **liste blanche** (`production`, `test`). Sont ainsi refusés :
`demo`, la valeur vide (= tous), et toute expression (`!`, `or`, `and`, parenthèses). L'invariant Terraform refuse les profils
`local`/`perf` et les contextes `demo`/`perf` dans la définition de tâche (mots entiers).

## Options écartées
- **Exempter `cidr_etablissement`** du pare-feu : ce sont les systèmes sources MLLP, pas le personnel.
- **Compter par (origine, identifiant) seulement** : aucune borne par adresse contre la pulvérisation (revue VM-02b, AC-2).
- **Relever la limite générale pour tous** : relâcherait la protection contre tout Internet pour servir quelques adresses connues.
- **Exempter les sorties déclarées de toute limite** : une sortie compromise ou mal déclarée n'aurait plus de borne.
- **Remplacement intégral à `POST /api/v1/acces/session`** : un client qui n'envoie que le délai d'inactivité effacerait la durée
  absolue du tenant (API3:2023).
- **Liste noire de contextes** (refuser `demo`) : une expression (`!production`) ou un contexte ajouté plus tard passerait.

## Conséquences
- (+) Un établissement derrière un NAT déclaré se connecte au changement de quart ; une personne qui s'acharne ne bloque qu'elle-même.
- (+) Une adresse ne peut pas épuiser les permis Argon2id au-delà de 300 tentatives par minute et par instance.
- (−) Un NAT **non déclaré** reste soumis à la règle 40 (2 000 / 5 min) et à la règle 35 : l'exploitation doit déclarer les
  sorties de chaque établissement.
- (−) Un établissement de plus de ~150 connexions par minute sur une même sortie recevra des 429 : quota à relever par la variable.
- (−) Les quotas applicatifs restent propres à chaque instance (à N instances, N fois le quota) ; le pare-feu borne l'ensemble.
- (−) Un nouveau contexte Liquibase admis en production impose de modifier la liste blanche (changement relu).
