import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useReferencesInventaire } from "../../application/cas-utilisation/useInventaire";
import { useLignesPrise, usePrise, useTerminerPrise } from "../../application/cas-utilisation/usePrisesInventaire";
import type { Prise, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { formaterInstant } from "../../domaine/regle/quantites";
import { libelleReference } from "../../domaine/regle/references";
import { CarteArticle } from "../composant/CarteArticle";
import { ErreurLecture } from "../composant/ErreurLecture";

const AUCUNE_REFERENCE: ReferencesInventaire = { motifs: [], periodicites: [], unites: [] };

function Articles({ prise, references, peutEcrire }: { readonly prise: Prise; readonly references: ReferencesInventaire;
  readonly peutEcrire: boolean }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const lignes = useLignesPrise(prise.id, page);
  if (lignes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (lignes.isError) return <ErreurLecture erreur={lignes.error} />;
  if (lignes.data.elements.length === 0) return <p>{t("inventaire.prise.aucunArticle")}</p>;
  return (
    <>
      <ul className="cartes-articles" aria-label={t("inventaire.prise.articles")}>
        {lignes.data.elements.map((ligne) => (
          <CarteArticle key={`${ligne.denreeId}-${prise.etat}`} priseId={prise.id} ligne={ligne} unites={references.unites}
            estModifiable={peutEcrire && prise.etat === "EN_COURS"} />
        ))}
      </ul>
      <Pagination page={lignes.data.page} totalPages={lignes.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** « Terminer la prise » : refusé tant qu'un écart reste à confirmer ou que rien n'est compté (409, message écrit). */
function Terminer({ prise }: { readonly prise: Prise }) {
  const { t } = useTranslation();
  const terminaison = useTerminerPrise(prise.id);
  return (
    <>
      {terminaison.error !== null && <AlerteErreur erreur={terminaison.error} />}
      <button type="button" disabled={terminaison.isPending} onClick={() => terminaison.mutate()}>{t("inventaire.prise.terminer")}</button>
    </>
  );
}

function EntetePrise({ prise, references }: { readonly prise: Prise; readonly references: ReferencesInventaire }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <h1>{t("inventaire.prise.titre", { periodicite: libelleReference(references.periodicites, prise.periodiciteId, i18n.language) })}</h1>
      <p aria-live="polite">{t("inventaire.prise.progression", { comptees: prise.comptees, total: prise.aCompter })}
        {prise.aConfirmer > 0 && ` ${t("inventaire.prise.aConfirmer", { count: prise.aConfirmer })}`}</p>
      {prise.etat === "TERMINEE" && prise.termineeLe !== null
        && <p className="avertissement">{t("inventaire.prise.terminee", { instant: formaterInstant(prise.termineeLe, i18n.language) })}</p>}
      {prise.etat === "EN_COURS" && <p>{t(prise.comptageAveugle ? "inventaire.prise.aveugle" : "inventaire.prise.pasAveugle",
        { seuil: prise.seuilEcart })}</p>}
    </>
  );
}

/** Prise d'inventaire (VF-11, EF-32, EF-63 ; maquette 14 tablette, en ligne) : compter chaque article, confirmer un écart, terminer. */
export function PagePriseInventaire({ peutEcrire }: { readonly peutEcrire: boolean }) {
  const { t } = useTranslation();
  const priseId = useParams()["priseId"] ?? "";
  const prise = usePrise(priseId);
  const references = useReferencesInventaire().data ?? AUCUNE_REFERENCE;
  if (prise.isPending) return <main><p role="status">{t("commun.chargement")}</p></main>;
  if (prise.isError) return <main><h1>{t("inventaire.prise.introuvable")}</h1><ErreurLecture erreur={prise.error} /></main>;
  const retour = `/site/prises-inventaire?site=${encodeURIComponent(prise.data.siteId)}`;
  return (
    <main>
      <EntetePrise prise={prise.data} references={references} />
      <Articles prise={prise.data} references={references} peutEcrire={peutEcrire} />
      <div className="actions actions-prise">
        <Link className="bouton" to={retour}>{t(prise.data.etat === "EN_COURS" ? "inventaire.prise.suspendre" : "inventaire.prise.retour")}</Link>
        {peutEcrire && prise.data.etat === "EN_COURS" && <Terminer prise={prise.data} />}
      </div>
    </main>
  );
}
