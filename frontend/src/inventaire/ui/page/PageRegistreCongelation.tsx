import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCongelations, useReferencesCongelation, useReferencesInventaire } from "../../application/cas-utilisation/useInventaire";
import type { Congelation } from "../../domaine/modele/Inventaire";
import { ErreurLecture } from "../composant/ErreurLecture";
import { FormulaireCongelation } from "../composant/FormulaireCongelation";
import { TableauCongelations } from "../composant/TableauCongelations";
import { ModaleRetrait } from "../modale/ModaleRetrait";

interface Proprietes {
  readonly siteId: string;
  /** `inventaire.ecrire` : saisie d'une congélation et retrait de portions de surplus. */
  readonly peutEnregistrer: boolean;
}

/** Ramène le focus sur la commande qui a ouvert la modale, une fois celle-ci fermée (WCAG 2.4.3). */
function useRetourFocus(ouverte: boolean): (commande: HTMLElement) => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (!ouverte) origine.current?.focus();
  }, [ouverte]);
  return (commande) => {
    origine.current = commande;
  };
}

function RegistreAuCongelateur({ siteId, peutEnregistrer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [tout, setTout] = useState(false);
  const [page, setPage] = useState(1);
  const [aRetirer, setARetirer] = useState<Congelation | null>(null);
  const retenirOrigine = useRetourFocus(aRetirer !== null);
  const registre = useCongelations(siteId, tout, page);
  const unites = useReferencesInventaire().data?.unites ?? [];
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("inventaire.congelation.auCongelateur")}</h2>
      <div className="case">
        <input id={id} type="checkbox" checked={tout} onChange={(evenement) => { setTout(evenement.currentTarget.checked); setPage(1); }} />
        <label htmlFor={id}>{t("inventaire.congelation.tout")}</label>
      </div>
      {registre.isPending && <p role="status">{t("commun.chargement")}</p>}
      {registre.isError && <ErreurLecture erreur={registre.error} />}
      {registre.data?.elements.length === 0 && <p>{t("inventaire.congelation.aucune")}</p>}
      {registre.data !== undefined && registre.data.elements.length > 0 && (
        <>
          <TableauCongelations congelations={registre.data.elements} unites={unites} peutEnregistrer={peutEnregistrer}
            onRetirer={(congelation, commande) => { retenirOrigine(commande); setARetirer(congelation); }} />
          <Pagination page={registre.data.page} totalPages={registre.data.totalPages} onChanger={setPage} />
        </>
      )}
      {aRetirer !== null && <ModaleRetrait siteId={siteId} congelation={aRetirer} onFermer={() => setARetirer(null)} />}
    </section>
  );
}

/**
 * Registre de congélation d'un site (VF-12, EF-44 ; maquette 15) : saisie à gauche avec `inventaire.ecrire`, « Au congélateur » à
 * droite ; la date limite d'utilisation est calculée. Offert dans l'onglet « Congélation » des registres du site.
 */
export function PageRegistreCongelation({ siteId, peutEnregistrer }: Proprietes) {
  const { t } = useTranslation();
  const references = useReferencesCongelation(siteId);
  if (references.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (references.isError) return <ErreurLecture erreur={references.error} />;
  return (
    <div className="disposition-registre">
      {peutEnregistrer && <FormulaireCongelation siteId={siteId} references={references.data} />}
      <RegistreAuCongelateur siteId={siteId} peutEnregistrer={peutEnregistrer} />
    </div>
  );
}
