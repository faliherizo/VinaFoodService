import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAccepterLigne, useLignes, useListe, useReferences } from "../../application/cas-utilisation/useTarification";
import { AUCUNE_REFERENCE, STATUTS_LIGNE, type LignePrix, type ListePrixDetail, type StatutLigne } from "../../domaine/modele/Tarification";
import { etatAffiche, nomFournisseur } from "../../domaine/regle/formatage";
import { capacites } from "../../domaine/regle/perimetre";
import { AlerteEcriture } from "../composant/AlerteEcriture";
import { TableauLignes } from "../composant/TableauLignes";
import { ModaleRejet } from "../modale/ModaleRejet";

interface Proprietes {
  /** `tarification.ecrire` : acceptation et rejet proposés, sur tout le tenant seulement (VF-03b). */
  readonly peutEcrire: boolean;
}

interface ProprietesLignes {
  readonly liste: ListePrixDetail;
  readonly statut: StatutLigne | "";
  readonly peutEcrire: boolean;
}

/** Lignes paginées de la liste ; une ligne en quarantaine s'accepte directement ou se rejette avec un motif (modale). */
function LignesDeLaListe({ liste, statut, peutEcrire }: ProprietesLignes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [rejet, setRejet] = useState<LignePrix | null>(null);
  const lignes = useLignes(liste.id, statut, page);
  const acceptation = useAccepterLigne(liste.id);
  const accepter = (ligne: LignePrix) => acceptation.mutate({ version: liste.version, saisie: ligne.numero });
  const annonce = lignes.isSuccess ? t("tarification.lignes.resultats", { count: lignes.data.total }) : t("commun.chargement");
  return (
    <>
      <p role="status" aria-live="polite">{lignes.isError ? "" : annonce}</p>
      {lignes.isError && <AlerteErreur erreur={lignes.error} />}
      {acceptation.isError && <AlerteEcriture erreur={acceptation.error} onRechargee={acceptation.reset} />}
      {lignes.isSuccess && lignes.data.elements.length > 0 && (
        <>
          <TableauLignes lignes={lignes.data.elements} enCours={acceptation.isPending}
            onAccepter={peutEcrire ? accepter : undefined} onRejeter={peutEcrire ? setRejet : undefined} />
          <Pagination page={lignes.data.page} totalPages={lignes.data.totalPages} onChanger={setPage} />
        </>
      )}
      {rejet !== null && <ModaleRejet listeId={liste.id} version={liste.version} ligne={rejet} onFermer={() => setRejet(null)} />}
    </>
  );
}

/** En-tête de la liste : fournisseur, période, source, état et compteurs, écrits en texte. */
function EnteteListe({ liste }: { readonly liste: ListePrixDetail }) {
  const { t } = useTranslation();
  return (
    <dl className="fiche-generale">
      <dt>{t("tarification.liste.enVigueurLe")}</dt>
      <dd>{liste.finVigueur === null ? t("tarification.listes.des", { debut: liste.enVigueurLe })
        : t("tarification.listes.periode", { debut: liste.enVigueurLe, fin: liste.finVigueur })}</dd>
      <dt>{t("tarification.liste.source")}</dt>
      <dd>{t(`tarification.source.${liste.source}`)}</dd>
      <dt>{t("tarification.liste.etat")}</dt>
      <dd>{t(`tarification.etatListe.${etatAffiche(liste)}`, { quarantaine: liste.enQuarantaine, erreurs: liste.enErreur })}</dd>
      <dt>{t("tarification.liste.lignes")}</dt>
      <dd>{t("tarification.liste.compteurs", { lignes: liste.nombreLignes, quarantaine: liste.enQuarantaine, erreurs: liste.enErreur })}</dd>
    </dl>
  );
}

/** Liste de prix d'un fournisseur (VF-03, CA-4 à CA-7) : rapport ligne par ligne, examen de la quarantaine. */
export function PageListePrix({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const idFiltre = useId();
  const [statut, setStatut] = useState<StatutLigne | "">("");
  const liste = useListe(id);
  const references = useReferences().data ?? AUCUNE_REFERENCE;
  return (
    <main>
      <p><Link to="/approvisionnement/prix">{t("tarification.retour")}</Link></p>
      {liste.isPending && <p role="status">{t("commun.chargement")}</p>}
      {liste.isError && <AlerteErreur erreur={liste.error} />}
      {liste.isSuccess && (
        <>
          <h1>{t("tarification.liste.titre", { fournisseur: nomFournisseur(references, liste.data.fournisseurId) })}</h1>
          <EnteteListe liste={liste.data} />
          <div className="champ filtre-statut">
            <label htmlFor={idFiltre}>{t("tarification.lignes.filtreStatut")}</label>
            <select id={idFiltre} value={statut} onChange={(evenement) => setStatut(evenement.target.value as StatutLigne | "")}>
              <option value="">{t("tarification.lignes.tousStatuts")}</option>
              {STATUTS_LIGNE.map((valeur) => <option key={valeur} value={valeur}>{t(`tarification.statut.${valeur}`)}</option>)}
            </select>
          </div>
          <LignesDeLaListe key={statut} liste={liste.data} statut={statut} peutEcrire={capacites(references.perimetre, { peutCharger: false, peutEcrire }).peutEcrire} />
        </>
      )}
    </main>
  );
}
