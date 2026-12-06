# ADR 0122 — Commandes aux fournisseurs : besoins calculés à la lecture, commande figée à la préparation, validation par une autre personne, bon PDF et avis au canal du fournisseur

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-09](../stories/VF-09.md) · **Exigences :** EF-36, EF-37
- **S'appuie sur :** [ADR 0121](0121-cout-previsionnel-par-convive-calcule-a-la-lecture.md) (parts égales entre les choix d'un
  repas), [ADR 0120](0120-cycle-de-menus-versionne-validation-par-une-autre-personne.md) (validation par une autre personne),
  [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) (offre du fournisseur du site),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue), [ADR 0014](0014-notifications-par-boite-d-envoi.md) (boîte
  d'envoi), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation), [ADR 0104](0104-recommandations-explicables-par-strategies.md)
  (résultat expliqué)

## Contexte

EF-36 demande des commandes préparées selon les **menus**, les **présences prévues**, l'**inventaire** et les **commandes en
attente** ; EF-37, un **bon de commande** transmis au fournisseur. Les menus approuvés existent (VF-08), les présences prévues
aussi (VF-16), les offres et prix des fournisseurs du site aussi (VF-03, VF-06). L'inventaire n'existe pas encore (VF-11, en
cours en parallèle) ; la réception non plus (VF-10). Une commande engage de l'argent : le chef qui la prépare ne doit pas pouvoir
l'envoyer seul. Le fournisseur n'a pas toujours de connecteur : un avis par courriel et la consultation dans le portail
suffisent au départ.

## Options

1. **Besoins stockés** : un traitement nocturne calcule et enregistre les besoins de chaque site ; la commande les lit.
2. **Besoins calculés à la lecture**, à partir des ports publiés des modules `menu`, `prevision`, `recette`, `catalogue` et
   `tarification`, sans rien enregistrer ; la **commande** fige, à sa préparation, ce qu'elle a retenu.
3. **Commande toujours recalculée** : la commande ne garde que ses quantités et relit besoins et prix à chaque lecture.

## Décision

Option 2.

- **Calcul.** `CalculBesoins` (domaine) multiplie les portions des recettes de chaque repas approuvé (`menu.MenusPublies`,
  nouveau) par les présences prévues de ce repas (`prevision.PrevisionsPubliees`, nouveau ; même stratégie que l'écran des
  prévisions), réparties entre les choix du repas par la politique `PolitiqueRepartitionPartsEgales` (règle publiée
  `parts-egales`, comme le coût prévisionnel). Les quantités des ingrédients sont converties en unité principale de la denrée.
  Le rapport publie ses **lacunes** : jours sans menu approuvé, repas sans prévision, recettes introuvables, ingrédients
  inconvertibles ; un besoin touché par une lacune est **partiel**, jamais compté à zéro en silence (ADR 0104).
- **Retranchements.** Besoin net = besoin des menus − stock disponible − quantité en attente, jamais négatif. Le stock passe par
  le port `StocksDisponibles` du module : son adaptateur rend **zéro** et `estStockTenu = false` jusqu'à l'inventaire (VF-11),
  qui le branchera sur sa lecture du stock théorique. La quantité **en attente** est celle des commandes `ENVOYEE` du site dont
  la livraison tombe entre aujourd'hui et la fin de la période (convertie en unité principale) ; la réception (VF-10) la
  soldera.
- **Préparation.** Pour un fournisseur sous contrat au site **le jour de la livraison**, `PolitiqueOffreLaMoinsChere` retient,
  par denrée, l'article au plus bas prix par unité principale (à prix égal, le plus petit code produit). La quantité proposée
  est le besoin net divisé par le facteur de l'article, **arrondi à l'unité de commande supérieure** (au plus 99 999). La
  commande **fige** chaque ligne : denrée, article, format, facteur, besoin des menus, stock, en attente, proposée, commandée,
  prix convenu. Une commande sans aucune ligne (aucun besoin net offert par ce fournisseur) est refusée. Au plus 500 lignes ;
  période de 1 à 31 jours ; numéro `C-AAAA-NNNN` tiré d'un compteur par tenant et par année.
- **États et validation.** `BROUILLON` → (soumettre, `approvisionnement.ecrire`) `A_VALIDER` → (valider et envoyer,
  `approvisionnement.valider`) `ENVOYEE`, ou (retourner avec un commentaire) `BROUILLON`. Seul le brouillon se modifie. La
  décision appartient à **une autre personne** que celle qui a soumis. Chaque écriture se fait sur la version lue (`If-Match`,
  409 nommant l'auteur). En défense en profondeur, deux déclencheurs PostgreSQL refusent une transition interdite et toute
  modification des lignes d'une commande qui n'est plus un brouillon.
- **Envoi.** La validation publie `BonDeCommandeEmis` ; dans la même transaction, le module `notification` prépare un avis
  (`BON_DE_COMMANDE`, type **adressé par l'événement**, que le tenant ne désigne pas) à l'adresse du **canal** du fournisseur,
  s'il en a une. L'avis contient un texte générique et un lien, jamais le contenu du bon. Le canal (courriel facultatif) est une
  donnée du tenant tenue par le module `approvisionnement`, réglée par une personne dont la portée couvre **tous** les sites
  (`approvisionnement.configurer`) et consignée au journal de configuration.
- **Bon de commande.** Rendu **à la demande** en PDF/A-2b balisé PDF/UA (`commun.infrastructure.pdf`), dans la langue demandée,
  sans les lignes à zéro, octet pour octet reproductible ; jamais stocké. Il n'existe que pour une commande envoyée.
- **Portée.** Une personne du donneur d'ordre ou du prestataire voit les commandes des sites de sa portée ; une personne
  rattachée à un **fournisseur** ne voit que les commandes **envoyées** qui lui sont adressées, et leur bon.

## Conséquences

- Les besoins suivent sans délai un menu approuvé, une prévision corrigée ou une commande envoyée ; rien n'est à réconcilier.
- Une commande garde ce qui a été décidé, même si le menu, la prévision ou le prix change ensuite : le bon envoyé est celui qui a
  été validé. La différence se lit en comparant la commande aux besoins du jour.
- L'inventaire et la réception s'ajoutent par leurs ports (`StocksDisponibles`, puis la quantité en attente soldée par la
  réception) sans changer le calcul.
- Le calcul lit plusieurs modules à chaque appel : la période est bornée à 31 jours et les lectures se font par lots
  d'identifiants ; le budget de temps est suivi au plan JMeter.
- L'avis par courriel dépend du canal saisi : un fournisseur sans canal consulte ses bons dans le portail ; « Renvoyer » un avis
  en échec reste à faire (boîte d'envoi, ADR 0014).

## Options écartées

- **Besoins stockés (option 1)** : un instantané nocturne est périmé dès qu'un menu ou une prévision change dans la journée, et il
  impose une réconciliation ; le volume (31 jours × denrées d'un site) se calcule en quelques dizaines de millisecondes.
- **Commande toujours recalculée (option 3)** : le bon envoyé changerait après coup avec un prix ou un menu ; le fournisseur et
  la vérification de la facture (VF-10) exigent un engagement figé.
- **Canal d'envoi dans le module `organisation`** : il aurait fallu étendre la fiche des partenaires et son journal pour une
  donnée propre à l'approvisionnement ; la fiche du partenaire pourra l'afficher par un port publié si le besoin se confirme.
- **Envoi par le chef seul** : contraire à la séparation des tâches que le client attend pour un engagement de dépense.
