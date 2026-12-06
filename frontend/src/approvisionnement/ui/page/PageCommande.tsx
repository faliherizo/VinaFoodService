import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import {
  useCanal, useCommande, useTelechargerBon, useTransitionCommande, useUnites, type TransitionCommande,
} from "../../application/cas-utilisation/useCommandes";
import type { Commande } from "../../domaine/modele/Commande";
import { estModifiable } from "../../domaine/regle/commandes";
import { BandeauCanal } from "../composant/BandeauCanal";
import { IndicateursCommande } from "../composant/IndicateursCommande";
import { TableauLignes } from "../composant/TableauLignes";
import { ModaleCanal } from "../modale/ModaleCanal";
import { ModaleRetourCommande } from "../modale/ModaleRetourCommande";

/** Ce que l'utilisatrice peut faire ; le serveur refuse de toute façon ce qui dépasse ses permissions. */
export interface PermissionsCommande {
  /** `approvisionnement.ecrire` : ajuster les quantités et soumettre. */
  readonly peutEcrire: boolean;
  /** `approvisionnement.valider` : valider et envoyer, ou retourner au chef. */
  readonly peutValider: boolean;
  /** `approvisionnement.configurer` : canal d'envoi du fournisseur. */
  readonly peutConfigurer: boolean;
}

interface ProprietesCommande {
  readonly commande: Commande;
  readonly permissions: PermissionsCommande;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
}

/** Refus d'une action : conflit de version (relire), sinon le code annoncé (même personne, commande vide…). */
function ErreurAction({ erreur, enRechargement, onRecharger }: { readonly erreur: Error; readonly enRechargement: boolean;
  readonly onRecharger: () => void }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  return <AlerteErreur erreur={erreur} />;
}

/** En-tête : état écrit, fournisseur, site, livraison, période des menus, soumission, décision et dernier retour. */
function EnteteCommande({ commande }: { readonly commande: Commande }) {
  const { t, i18n } = useTranslation();
  const date = (iso: string) => formaterDateCivile(iso, i18n.language);
  return (
    <>
      <p className="sous-titre-recette">
        <span>{t("approvisionnement.commande.resume", { fournisseur: commande.fournisseur || t("approvisionnement.inconnu"),
          site: commande.site || t("approvisionnement.inconnu"), livraison: date(commande.livraisonLe) })}</span>
        <span className="pastille">{t(`approvisionnement.etat.${commande.etat}`)}</span>
      </p>
      <p>{t("approvisionnement.commande.periode", { du: date(commande.du), au: date(commande.au) })}</p>
      {commande.soumission !== null && <p>{t("approvisionnement.commande.soumisePar", { auteur: commande.soumission.par })}</p>}
      {commande.decision !== null && <p>{t("approvisionnement.commande.decidePar", { auteur: commande.decision.par })}</p>}
      {commande.commentaire !== null && (
        <div className="bandeau-version">
          <p>{t("approvisionnement.commande.commentaireRetour")}</p>
          <span>{commande.commentaire}</span>
        </div>)}
    </>
  );
}

/** Bon PDF de la commande envoyée, dans la langue de l'interface. */
function BoutonBon({ commande }: { readonly commande: Commande }) {
  const { t, i18n } = useTranslation();
  const bon = useTelechargerBon(commande.id);
  const enregistrer = useEnregistrerFichier();
  return (
    <>
      <button type="button" disabled={bon.isPending} onClick={() => bon.mutate(i18n.language, { onSuccess: enregistrer })}>
        {t("approvisionnement.commande.bon")}</button>
      {bon.isError && <AlerteErreur erreur={bon.error} />}
    </>
  );
}

interface ProprietesActions {
  readonly commande: Commande;
  readonly permissions: PermissionsCommande;
  readonly enCours: boolean;
  readonly onAgir: (transition: TransitionCommande) => void;
  readonly onRetourner: () => void;
}

/** Commandes selon l'état et le rôle : chef « Soumettre au conseiller » ; conseiller « Valider et envoyer », « Retourner au chef ». */
function ActionsCommande({ commande, permissions, enCours, onAgir, onRetourner }: ProprietesActions) {
  const { t } = useTranslation();
  const seSoumet = permissions.peutEcrire && estModifiable(commande.etat);
  const seDecide = permissions.peutValider && commande.etat === "A_VALIDER";
  return (
    <div className="actions commandes-recette">
      {seSoumet && <button type="button" className="principal" disabled={enCours}
        onClick={() => onAgir({ nature: "soumission", version: commande.version })}>{t("approvisionnement.commande.soumettre")}</button>}
      {seDecide && <button type="button" className="principal" disabled={enCours}
        onClick={() => onAgir({ nature: "validation", version: commande.version })}>{t("approvisionnement.commande.valider")}</button>}
      {seDecide && <button type="button" onClick={onRetourner}>{t("approvisionnement.commande.retourner")}</button>}
      {commande.etat === "ENVOYEE" && <BoutonBon commande={commande} />}
    </div>
  );
}

/** Canal d'envoi du fournisseur et sa modale de réglage (`approvisionnement.configurer`). */
function CanalDeLaCommande({ commande, peutConfigurer }: { readonly commande: Commande; readonly peutConfigurer: boolean }) {
  const [ouvert, setOuvert] = useState(false);
  const canal = useCanal(commande.fournisseurId).data;
  return (
    <>
      <BandeauCanal fournisseur={commande.fournisseur} canal={canal} onRegler={peutConfigurer ? () => setOuvert(true) : undefined} />
      {ouvert && canal !== undefined && <ModaleCanal fournisseurId={commande.fournisseurId} fournisseur={commande.fournisseur}
        canal={canal} onFermer={() => setOuvert(false)} />}
    </>
  );
}

/** Commande lue : en-tête, actions, indicateurs, formule, canal et lignes. */
function ContenuCommande({ commande, permissions, enRechargement, onRecharger }: ProprietesCommande) {
  const { t } = useTranslation();
  const [retour, setRetour] = useState(false);
  const transition = useTransitionCommande(commande.id);
  const unites = useUnites().data ?? [];
  const agir = (action: TransitionCommande) => transition.mutate(action);
  const commander = permissions.peutEcrire && estModifiable(commande.etat)
    ? (ligne: { readonly denreeId: string }, quantite: number) => agir({ nature: "quantite", denreeId: ligne.denreeId, quantite,
      version: commande.version }) : undefined;
  return (
    <>
      <EnteteCommande commande={commande} />
      <ActionsCommande commande={commande} permissions={permissions} enCours={transition.isPending} onAgir={agir}
        onRetourner={() => setRetour(true)} />
      {transition.error !== null && <ErreurAction erreur={transition.error} enRechargement={enRechargement}
        onRecharger={() => { onRecharger(); transition.reset(); }} />}
      <IndicateursCommande commande={commande} />
      <p className="formule-besoin">{t("approvisionnement.commande.formule")}</p>
      <CanalDeLaCommande commande={commande} peutConfigurer={permissions.peutConfigurer} />
      <TableauLignes lignes={commande.lignesCommandees} unites={unites} onCommander={commander} enCours={transition.isPending} />
      {retour && <ModaleRetourCommande commande={commande} onFermer={() => setRetour(false)} />}
    </>
  );
}

/** Commande à un fournisseur (VF-09, EF-36, EF-37 ; maquette 12) : quantités, validation, bon PDF et canal d'envoi. */
export function PageCommande(permissions: PermissionsCommande) {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const commande = useCommande(id);
  return (
    <main>
      <p><Link to="/approvisionnement/commandes">{t("approvisionnement.commande.retourListe")}</Link></p>
      <h1>{commande.data === undefined ? t("approvisionnement.commande.titre") : commande.data.numero}</h1>
      {commande.isPending && <p role="status">{t("commun.chargement")}</p>}
      {commande.isError && <AlerteErreur erreur={commande.error} />}
      {commande.data !== undefined && <ContenuCommande commande={commande.data} permissions={permissions}
        enRechargement={commande.isFetching} onRecharger={() => { void commande.refetch(); }} />}
    </main>
  );
}
