import type { UseMutationResult } from "@tanstack/react-query";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import {
  useActionReception, useLieuxReception, useMotifsRetour, useReception, type ActionReception,
} from "../../application/cas-utilisation/useReceptions";
import type { ArticleReception, EtapeReception, MotifRetour, Reception } from "../../domaine/modele/Reception";
import {
  estEnCours, etapeDeReprise, etapeVoisine, etatAffiche, peutJoindrePhoto, propositionAvis,
} from "../../domaine/regle/receptions";
import { EtapeArticles, type ContexteArticles } from "../composant/EtapeArticles";
import { EtapeAttestation } from "../composant/EtapeAttestation";
import { EtapeBon } from "../composant/EtapeBon";
import { EtapeRetours } from "../composant/EtapeRetours";
import { EtapesReception } from "../composant/EtapesReception";
import { ResumeAvisLivraison } from "../composant/ResumeAvisLivraison";
import { ModaleConstat } from "../modale/ModaleConstat";
import { ModaleSoldeReliquat } from "../modale/ModaleSoldeReliquat";

const RETOUR_LISTE = "/approvisionnement/receptions";

interface ProprietesContenu {
  readonly reception: Reception;
  /** `approvisionnement.recevoir` : commencer, constater et attester. */
  readonly peutRecevoir: boolean;
  readonly enRechargement: boolean;
  readonly onRecharger: () => void;
}

/** Refus d'une action : conflit de version (relire), refus par champ (sous le champ, au bon), sinon le code annoncé. */
function ErreurAction({ erreur, enRechargement, onRecharger }: { readonly erreur: Error; readonly enRechargement: boolean;
  readonly onRecharger: () => void }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  if (erreur instanceof ErreurApi && erreur.erreurs.length > 0) return null;
  return <AlerteErreur erreur={erreur} />;
}

/** Étape précédente, étape suivante (principale) et « Terminer plus tard » : chaque constat est déjà enregistré. */
function NavigationEtapes({ etape, estCommencee, onChoisir }: { readonly etape: EtapeReception; readonly estCommencee: boolean;
  readonly onChoisir: (etape: EtapeReception) => void }) {
  const { t } = useTranslation();
  const precedente = etapeVoisine(etape, -1);
  const suivante = etapeVoisine(etape, 1);
  return (
    <div className="actions navigation-etapes">
      <button type="button" disabled={precedente === etape} onClick={() => onChoisir(precedente)}>
        {t("approvisionnement.reception.precedente")}</button>
      <button type="button" className="principal" disabled={suivante === etape || !estCommencee} onClick={() => onChoisir(suivante)}>
        {t("approvisionnement.reception.suivante")}</button>
      <Link className="bouton" to={RETOUR_LISTE}>{t("approvisionnement.reception.terminerPlusTard")}</Link>
    </div>
  );
}

/** En-tête : fournisseur, site, livraison prévue, rang de la livraison (à partir de la deuxième, VF-91) et état de la réception. */
function EnteteReception({ reception }: { readonly reception: Reception }) {
  const { t, i18n } = useTranslation();
  const commande = reception.commande;
  return (
    <p className="sous-titre-recette">
      <span>{t("approvisionnement.commande.resume", { fournisseur: commande.fournisseur || t("approvisionnement.inconnu"),
        site: commande.site || t("approvisionnement.inconnu"), livraison: formaterDateCivile(commande.livraisonLe, i18n.language) })}</span>
      {reception.rang > 1 && <span>{t("approvisionnement.reception.livraisons.rang", { rang: reception.rang })}</span>}
      <span className="pastille">{t(`approvisionnement.receptions.etat.${etatAffiche(reception)}`)}</span>
    </p>
  );
}

interface ProprietesEtape {
  readonly etape: EtapeReception;
  readonly reception: Reception;
  readonly peutRecevoir: boolean;
  readonly motifs: readonly MotifRetour[];
  readonly action: UseMutationResult<void, Error, ActionReception>;
  readonly contexte: ContexteArticles;
  readonly onAgir: (action: ActionReception) => void;
  readonly onConstater: (article: ArticleReception) => void;
  readonly onEtape: (etape: EtapeReception) => void;
  readonly onSolder: () => void;
}

/** Étape courante du parcours ; l'article courant se garde d'une visite à l'autre de l'étape des articles. */
function EtapeCourante({ etape, reception, peutRecevoir, motifs, action, contexte, onAgir, onConstater, onEtape, onSolder }: ProprietesEtape) {
  const { t } = useTranslation();
  const [rang, setRang] = useState(0);
  return (
    <section className="disposition-registre etape-reception" aria-labelledby="titre-etape">
      <h2 id="titre-etape">{t(`approvisionnement.reception.etape.${etape}`)}</h2>
      {etape === "bon" && <EtapeBon reception={reception} peutRecevoir={peutRecevoir} erreur={action.error} enCours={action.isPending}
        onAgir={onAgir} />}
      {etape === "articles" && <EtapeArticles articles={reception.articles} contexte={contexte} avis={reception.avis} rang={rang}
        onChoisir={setRang}
        onConstater={peutRecevoir && estEnCours(reception) ? onConstater : undefined} />}
      {etape === "retours" && <EtapeRetours reception={reception} motifs={motifs} />}
      {etape === "attestation" && <EtapeAttestation reception={reception} peutRecevoir={peutRecevoir} enCours={action.isPending}
        onAgir={onAgir} onLivraisonSuivante={() => onEtape("bon")} onSolder={onSolder} />}
    </section>
  );
}

/** Réception lue : en-tête, avis du fournisseur (VF-53), étapes, étape courante, modale de constat et annonces (`aria-live`). */
function ContenuReception({ reception, peutRecevoir, enRechargement, onRecharger }: ProprietesContenu) {
  const { t } = useTranslation();
  const [etape, setEtape] = useState<EtapeReception>(() => etapeDeReprise(reception));
  const [constate, setConstate] = useState<ArticleReception | null>(null);
  const [message, setMessage] = useState("");
  const [solde, setSolde] = useState(false);
  const action = useActionReception(reception.commande.id);
  const motifs = useMotifsRetour().data ?? [];
  const lieux = useLieuxReception(reception.commande.id, peutRecevoir).data ?? [];
  const contexte: ContexteArticles = { commandeId: reception.commande.id, lieux,
    peutJoindre: (article) => peutRecevoir && peutJoindrePhoto(reception, article),
    onJointe: (article) => setMessage(t("approvisionnement.reception.message.photo", { denree: article.denree })) };
  const agir = (choisie: ActionReception) => action.mutate(choisie, { onSuccess: () => {
    setMessage(t(`approvisionnement.reception.message.${choisie.nature === "commencement" ? "commencee" : "attestee"}`));
    if (choisie.nature === "commencement") setEtape("articles");
  } });
  const estCommencee = reception.etat !== "A_RECEVOIR";
  return (
    <>
      <EnteteReception reception={reception} />
      <p role="status" aria-live="polite" className="annonce-reception">{message}</p>
      {reception.avis !== null && <ResumeAvisLivraison avis={reception.avis} />}
      <EtapesReception courante={etape} estCommencee={estCommencee} onChoisir={setEtape} />
      {action.error !== null && <ErreurAction erreur={action.error} enRechargement={enRechargement}
        onRecharger={() => { onRecharger(); action.reset(); }} />}
      <EtapeCourante etape={etape} reception={reception} peutRecevoir={peutRecevoir} motifs={motifs} action={action} contexte={contexte}
        onAgir={agir} onConstater={setConstate} onEtape={setEtape} onSolder={() => setSolde(true)} />
      <NavigationEtapes etape={etape} estCommencee={estCommencee} onChoisir={setEtape} />
      {constate !== null && <ModaleConstat reception={reception} article={constate} motifs={motifs}
        proposition={constate.constat === null ? propositionAvis(reception.avis, constate) : null} onFermer={() => setConstate(null)}
        onEnregistre={() => { setMessage(t("approvisionnement.reception.message.constat", { denree: constate.denree })); setConstate(null); }} />}
      {solde && <ModaleSoldeReliquat reception={reception} onFermer={() => setSolde(false)}
        onSolde={() => { setMessage(t("approvisionnement.reception.message.soldee")); setSolde(false); }} />}
    </>
  );
}

/** Réception d'une commande envoyée (VF-10, EF-39 à EF-42 ; maquette 13, tablette) : bon, articles, retours et attestation. */
export function PageReception({ peutRecevoir }: { readonly peutRecevoir: boolean }) {
  const { t } = useTranslation();
  const id = String(useParams()["commande"]);
  const reception = useReception(id);
  return (
    <main className="page-reception">
      <p><Link to={RETOUR_LISTE}>{t("approvisionnement.reception.retourListe")}</Link></p>
      <h1>{reception.data === undefined ? t("approvisionnement.reception.titre") : reception.data.commande.numero}</h1>
      {reception.isPending && <p role="status">{t("commun.chargement")}</p>}
      {reception.isError && <AlerteErreur erreur={reception.error} />}
      {reception.data !== undefined && <ContenuReception reception={reception.data} peutRecevoir={peutRecevoir}
        enRechargement={reception.isFetching} onRecharger={() => { void reception.refetch(); }} />}
    </main>
  );
}
