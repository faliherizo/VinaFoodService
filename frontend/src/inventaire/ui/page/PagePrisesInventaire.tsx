import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate, useSearchParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useReferencesInventaire, useSyntheseSite, useValeursSites } from "../../application/cas-utilisation/useInventaire";
import { useCommencerPrise, usePrises } from "../../application/cas-utilisation/usePrisesInventaire";
import type { PriseEnCours, Reference } from "../../domaine/modele/Inventaire";
import { formaterInstant } from "../../domaine/regle/quantites";
import { enVigueur, libelleReference } from "../../domaine/regle/references";
import { ChoixSite } from "../composant/ChoixSite";
import { ErreurLecture } from "../composant/ErreurLecture";
import { TableauPrises } from "../composant/TableauPrises";

function chemin(priseId: string, siteId: string): string {
  return `/site/prises-inventaire/${encodeURIComponent(priseId)}?site=${encodeURIComponent(siteId)}`;
}

/** Une seule prise en cours par site : on la reprend (même commencée sur un autre appareil). */
function PriseCommencee({ prise, siteId, periodicites }: { readonly prise: PriseEnCours; readonly siteId: string;
  readonly periodicites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <section aria-labelledby={id}>
      <h2 id={id}>{t("inventaire.prises.enCours")}</h2>
      <p>{t("inventaire.prises.commencee", { periodicite: libelleReference(periodicites, prise.periodiciteId, i18n.language),
        auteur: prise.commenceePar ?? t("inventaire.auteurInconnu"), instant: formaterInstant(prise.commenceeLe, i18n.language) })}</p>
      <Link className="bouton" to={chemin(prise.id, siteId)}>{t("inventaire.prises.reprendre")}</Link>
    </section>
  );
}

/** Commencer une prise : la périodicité vient des catalogues du tenant (quotidienne, hebdomadaire, mensuelle…). */
function CommencerPrise({ siteId, periodicites }: { readonly siteId: string; readonly periodicites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const navigation = useNavigate();
  const commencement = useCommencerPrise();
  const commencer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const periodiciteId = valeurDuChamp(new FormData(evenement.currentTarget), "periodiciteId");
    commencement.mutate({ siteId, periodiciteId }, { onSuccess: (priseId) => { void navigation(chemin(priseId, siteId)); } });
  };
  const erreur = commencement.error;
  const estErreurDeChamp = erreur instanceof ErreurApi && erreur.erreurDuChamp("periodiciteId") !== undefined;
  return (
    <section aria-labelledby={id}>
      <h2 id={id}>{t("inventaire.prises.commencer")}</h2>
      <form onSubmit={commencer} noValidate>
        <ChampSelection libelle={t("inventaire.prises.periodicite")} nom="periodiciteId" erreur={erreur}
          optionVide={t("inventaire.prises.choisirPeriodicite")}
          options={enVigueur(periodicites).map((periodicite) => ({ valeur: periodicite.id,
            libelle: libelleReference(periodicites, periodicite.id, i18n.language) }))} />
        {erreur !== null && !estErreurDeChamp && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" disabled={commencement.isPending}>{t("inventaire.prises.commencerAction")}</button>
        </div>
      </form>
    </section>
  );
}

function Historique({ siteId, periodicites }: { readonly siteId: string; readonly periodicites: readonly Reference[] }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const prises = usePrises(siteId, page);
  if (prises.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (prises.isError) return <ErreurLecture erreur={prises.error} />;
  if (prises.data.elements.length === 0) return <p>{t("inventaire.prises.aucune")}</p>;
  return (
    <>
      <TableauPrises prises={prises.data.elements} periodicites={periodicites} siteId={siteId} />
      <Pagination page={prises.data.page} totalPages={prises.data.totalPages} onChanger={setPage} />
    </>
  );
}

function PrisesDuSite({ siteId, peutEcrire, periodicites }: { readonly siteId: string; readonly peutEcrire: boolean;
  readonly periodicites: readonly Reference[] }) {
  const { t } = useTranslation();
  const id = useId();
  const synthese = useSyntheseSite(siteId);
  if (synthese.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (synthese.isError) return <ErreurLecture erreur={synthese.error} />;
  const enCours = synthese.data.priseEnCours;
  return (
    <>
      {enCours !== null && <PriseCommencee prise={enCours} siteId={siteId} periodicites={periodicites} />}
      {enCours === null && peutEcrire && <CommencerPrise siteId={siteId} periodicites={periodicites} />}
      <section aria-labelledby={id}>
        <h2 id={id}>{t("inventaire.prises.historique")}</h2>
        <Historique siteId={siteId} periodicites={periodicites} />
      </section>
    </>
  );
}

/** Prises d'inventaire d'un site (VF-11, EF-32 ; maquette 14 tablette) : commencer, reprendre, historique. */
export function PagePrisesInventaire({ peutEcrire }: { readonly peutEcrire: boolean }) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const siteId = parametres.get("site") ?? "";
  const valeurs = useValeursSites();
  const periodicites = useReferencesInventaire().data?.periodicites ?? [];
  return (
    <main>
      <h1>{t("inventaire.prises.titre")}</h1>
      <p>{t("inventaire.prises.explication")}</p>
      {valeurs.isError && <AlerteErreur erreur={valeurs.error} />}
      <ChoixSite sites={valeurs.data ?? []} siteId={siteId} onChoisir={(id) => setParametres(id === "" ? {} : { site: id })} />
      {siteId === "" ? <p>{t("inventaire.prises.invitationSite")}</p>
        : <PrisesDuSite key={siteId} siteId={siteId} peutEcrire={peutEcrire} periodicites={periodicites} />}
    </main>
  );
}
