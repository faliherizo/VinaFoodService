import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParametres, useReferences, useResumeQuarantaine } from "../../application/cas-utilisation/useTarification";
import type { References } from "../../domaine/modele/Tarification";
import { aExaminer } from "../../domaine/regle/formatage";
import { BandeauQuarantaine } from "../composant/BandeauQuarantaine";
import { CarteChargement } from "../composant/CarteChargement";
import { CarteSeuil } from "../composant/CarteSeuil";
import { Onglets } from "../composant/Onglets";
import { SectionContrats } from "../composant/SectionContrats";
import { SectionListes } from "../composant/SectionListes";
import { ModaleNouveauContrat } from "../modale/ModaleNouveauContrat";
import { ModaleSeuil } from "../modale/ModaleSeuil";

const AUCUNE_REFERENCE: References = { fournisseurs: [], sites: [] };
const ONGLET_QUARANTAINE = 2;

interface Proprietes {
  /** `tarification.charger` : la carte de chargement est proposée. */
  readonly peutCharger: boolean;
  /** `tarification.ecrire` : seuil et nouveau contrat proposés (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

interface ProprietesOnglet {
  readonly references: References;
  readonly peutCharger: boolean;
  readonly peutEcrire: boolean;
}

/** Onglet « Listes de prix » : seuil du tenant, carte de chargement, listes paginées. */
function OngletListes({ references, peutCharger, peutEcrire }: ProprietesOnglet) {
  const parametres = useParametres();
  const [seuil, setSeuil] = useState(false);
  return (
    <>
      {parametres.isSuccess && <CarteSeuil parametres={parametres.data} onModifier={peutEcrire ? () => setSeuil(true) : undefined} />}
      {peutCharger && <CarteChargement references={references} />}
      <SectionListes references={references} quarantaine={false} />
      {seuil && parametres.isSuccess && <ModaleSeuil parametres={parametres.data} onFermer={() => setSeuil(false)} />}
    </>
  );
}

/** Onglet « Contrats d'approvisionnement » : contrats paginés, création d'un contrat. */
function OngletContrats({ references, peutEcrire }: Omit<ProprietesOnglet, "peutCharger">) {
  const { t } = useTranslation();
  const [creation, setCreation] = useState(false);
  return (
    <>
      {peutEcrire && (
        <div className="actions">
          <button type="button" onClick={() => setCreation(true)}>{t("tarification.contrat.nouveau")}</button>
        </div>
      )}
      <SectionContrats references={references} />
      {creation && <ModaleNouveauContrat references={references} onFermer={() => setCreation(false)} />}
    </>
  );
}

/**
 * Prix fournisseurs et contrats d'approvisionnement (VF-03, EF-09, EF-43 ; maquette 05) : un prix s'ajoute pour une période, il ne
 * s'écrase jamais ; un prix suspect reste en quarantaine jusqu'à son examen.
 */
export function PagePrixContrats({ peutCharger, peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const [actif, setActif] = useState(0);
  const references = useReferences().data ?? AUCUNE_REFERENCE;
  const resume = useResumeQuarantaine();
  const nombre = resume.isSuccess ? aExaminer(resume.data) : 0;
  return (
    <main>
      <h1>{t("tarification.titre")}</h1>
      <p>{t("tarification.explication")}</p>
      {resume.isSuccess && <BandeauQuarantaine resume={resume.data} onExaminer={() => setActif(ONGLET_QUARANTAINE)} />}
      <Onglets libelle={t("tarification.onglets")} actif={actif} onChanger={setActif} onglets={[
        { cle: "listes", libelle: t("tarification.onglet.listes"),
          contenu: <OngletListes references={references} peutCharger={peutCharger} peutEcrire={peutEcrire} /> },
        { cle: "contrats", libelle: t("tarification.onglet.contrats"),
          contenu: <OngletContrats references={references} peutEcrire={peutEcrire} /> },
        { cle: "quarantaine", libelle: t("tarification.onglet.quarantaine", { nombre }),
          contenu: <SectionListes references={references} quarantaine /> },
      ]} />
    </main>
  );
}
