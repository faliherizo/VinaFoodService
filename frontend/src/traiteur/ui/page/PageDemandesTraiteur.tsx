import { useEffect, useRef, useState, type RefObject, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDemandesSite, useReferencesTraiteur } from "../../application/cas-utilisation/useTraiteur";
import type { ReferencesTraiteur } from "../../domaine/modele/Traiteur";
import { ETATS_PAR_ONGLET, ONGLETS, ongletDemande, type Onglet } from "../../domaine/regle/traiteur";
import { DetailDemandeTraiteur } from "../composant/DetailDemandeTraiteur";
import { OngletsTraiteur } from "../composant/OngletsTraiteur";
import { TableauDemandes } from "../composant/TableauDemandes";
import { ModaleParametresTraiteur } from "../modale/ModaleParametresTraiteur";
import { ModaleRefus } from "../modale/ModaleRefus";

export interface DroitsExamenTraiteur {
  /** `traiteur.examiner` : décisions, proposition, estimation et service. */
  readonly peutExaminer: boolean;
  /** `traiteur.parametrer` : délai minimal du tenant. */
  readonly peutParametrer: boolean;
}

interface Adresse {
  readonly siteId: string;
  readonly onglet: Onglet;
  readonly page: number;
  readonly demande: string;
}

/** Site, onglet, page et demande choisis, lus dans l'adresse ; une page illisible ramène à la première. */
function lireAdresse(parametres: URLSearchParams): Adresse {
  const page = Number(parametres.get("page"));
  return { siteId: parametres.get("siteId") ?? "", onglet: ongletDemande(parametres.get("onglet")),
    page: Number.isInteger(page) && page > 1 ? page : 1, demande: parametres.get("demande") ?? "" };
}

/**
 * Ramène le focus sur la commande qui a ouvert une modale, une fois celle-ci fermée (WCAG 2.4.3) ; si la décision l'a retirée
 * de la page, sur la zone de secours, pour que le focus ne retombe pas au début du document.
 */
function useRetourFocus(ouverte: boolean, secours?: RefObject<HTMLElement | null>): (commande: HTMLElement) => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (ouverte || origine.current === null) return;
    (origine.current.isConnected ? origine.current : secours?.current)?.focus();
  }, [ouverte, secours]);
  return (commande) => {
    origine.current = commande;
  };
}

function ChoixSite({ references, siteId, onAfficher }: { readonly references: ReferencesTraiteur; readonly siteId: string;
  readonly onAfficher: (siteId: string) => void }) {
  const { t } = useTranslation();
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onAfficher(valeurDuChamp(new FormData(evenement.currentTarget), "siteId"));
  };
  return (
    <form onSubmit={afficher} noValidate aria-label={t("traiteur.examen.choixSite")} className="filtres">
      <ChampSelection key={siteId} libelle={t("traiteur.demande.site")} nom="siteId" erreur={null} valeurInitiale={siteId}
        options={references.sites.map((site) => ({ valeur: site.id, libelle: site.nom }))} optionVide={t("traiteur.choisir")} />
      <button type="submit">{t("traiteur.examen.afficher")}</button>
    </form>
  );
}

interface ProprietesExamen {
  readonly references: ReferencesTraiteur;
  readonly adresse: Adresse;
  readonly peutExaminer: boolean;
  readonly onAdresse: (suivante: Partial<Adresse>) => void;
}

function Examen({ references, adresse, peutExaminer, onAdresse }: ProprietesExamen) {
  const { t } = useTranslation();
  const [annonce, setAnnonce] = useState("");
  const [refusDe, setRefusDe] = useState<string | null>(null);
  const zoneDetail = useRef<HTMLElement | null>(null);
  const retenirOrigine = useRetourFocus(refusDe !== null, zoneDetail);
  const nombre = useDemandesSite(adresse.siteId, ETATS_PAR_ONGLET.aExaminer, 1).data?.total ?? 0;
  const onglets = ONGLETS.map((cle) => ({ cle, libelle: t(`traiteur.examen.onglet.${cle}`, { nombre }) }));
  return (
    <>
      <p role="status">{annonce}</p>
      <div className="disposition-examen">
        <OngletsTraiteur libelle={t("traiteur.examen.onglets")} onglets={onglets} actif={adresse.onglet}
          onChoisir={(cle) => { onAdresse({ onglet: ongletDemande(cle), page: 1, demande: "" }); }}>
          <TableauDemandes siteId={adresse.siteId} etats={ETATS_PAR_ONGLET[adresse.onglet]} page={adresse.page}
            typesTraiteur={references.typesTraiteur} demandeChoisie={adresse.demande} onPage={(page) => { onAdresse({ page }); }}
            onChoisir={(demande) => { setAnnonce(""); onAdresse({ demande: demande.id }); }} />
        </OngletsTraiteur>
        {adresse.demande !== "" && (
          <DetailDemandeTraiteur key={adresse.demande} demandeId={adresse.demande} references={references} peutExaminer={peutExaminer}
            zone={zoneDetail} onAnnonce={setAnnonce} onFermer={() => { onAdresse({ demande: "" }); }}
            onRefuser={(demandeId, commande) => { retenirOrigine(commande); setRefusDe(demandeId); }} />
        )}
      </div>
      {refusDe !== null && (
        <ModaleRefus demandeId={refusDe} onFermer={() => { setRefusDe(null); }}
          onRefusee={() => { setRefusDe(null); setAnnonce(t("traiteur.decision.annonce.REFUSER")); }} />
      )}
    </>
  );
}

/** « Demandes de traiteur » d'un site (maquette 20, portable) : une demande acceptée crée une production et sa sortie d'inventaire. */
export function PageDemandesTraiteur({ peutExaminer, peutParametrer }: DroitsExamenTraiteur) {
  const { t } = useTranslation();
  const references = useReferencesTraiteur();
  const [parametres, setParametres] = useSearchParams();
  const [parametresOuverts, setParametresOuverts] = useState(false);
  const retenirOrigine = useRetourFocus(parametresOuverts);
  const adresse = lireAdresse(parametres);
  const naviguer = (suivante: Partial<Adresse>) => {
    const fusion = { ...adresse, ...suivante };
    setParametres(new URLSearchParams({ siteId: fusion.siteId, onglet: fusion.onglet, page: String(fusion.page), demande: fusion.demande }));
  };
  return (
    <main>
      <h1>{t("traiteur.examen.titre")}</h1>
      <p>{t("traiteur.examen.explication")}</p>
      {peutParametrer && (
        <div className="actions">
          <button type="button" onClick={(evenement) => { retenirOrigine(evenement.currentTarget); setParametresOuverts(true); }}>
            {t("traiteur.parametres.ouvrir")}
          </button>
        </div>
      )}
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.isSuccess && (
        <>
          <ChoixSite references={references.data} siteId={adresse.siteId}
            onAfficher={(siteId) => { naviguer({ siteId, onglet: "aExaminer", page: 1, demande: "" }); }} />
          {adresse.siteId === "" ? <p>{t("traiteur.examen.choisirSite")}</p>
            : <Examen references={references.data} adresse={adresse} peutExaminer={peutExaminer} onAdresse={naviguer} />}
        </>
      )}
      {parametresOuverts && (
        <ModaleParametresTraiteur typesTraiteur={references.data?.typesTraiteur ?? []} onFermer={() => { setParametresOuverts(false); }} />
      )}
    </main>
  );
}
