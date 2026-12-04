import { useState, type ReactNode } from "react";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useTranslation } from "react-i18next";
import { useParametres, useReferences, useResumeQuarantaine } from "../../application/cas-utilisation/useTarification";
import { AUCUNE_REFERENCE, type References } from "../../domaine/modele/Tarification";
import { aExaminer } from "../../domaine/regle/formatage";
import { capacites, type Capacites } from "../../domaine/regle/perimetre";
import { BandeauQuarantaine } from "../composant/BandeauQuarantaine";
import { CarteChargement } from "../composant/CarteChargement";
import { CarteSeuil } from "../composant/CarteSeuil";
import { Onglets } from "../composant/Onglets";
import { SectionContrats } from "../composant/SectionContrats";
import { SectionListes } from "../composant/SectionListes";
import { ModaleNouveauContrat } from "../modale/ModaleNouveauContrat";
import { ModaleSeuil } from "../modale/ModaleSeuil";

interface Proprietes {
  /** `tarification.charger` : la carte de chargement est proposée. */
  readonly peutCharger: boolean;
  /** `tarification.ecrire` : seuil, examen et nouveau contrat proposés sur tout le tenant (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

interface ProprietesOnglet {
  readonly references: References;
  readonly peutCharger: boolean;
  readonly peutEcrire: boolean;
}

interface Onglet {
  readonly cle: string;
  readonly libelle: string;
  readonly contenu: ReactNode;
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

/** Onglets proposés selon le périmètre : les contrats sont fermés au fournisseur (VF-03b, CA-6). */
function useOnglets(references: References, offertes: Capacites, nombre: number): readonly Onglet[] {
  const { t } = useTranslation();
  const listes = { cle: "listes", libelle: t("tarification.onglet.listes"), contenu: <OngletListes references={references}
    peutCharger={offertes.peutCharger} peutEcrire={offertes.peutEcrire} /> };
  const contrats = { cle: "contrats", libelle: t("tarification.onglet.contrats"),
    contenu: <OngletContrats references={references} peutEcrire={offertes.peutEcrire} /> };
  const quarantaine = { cle: "quarantaine", libelle: t("tarification.onglet.quarantaine", { nombre }),
    contenu: <SectionListes references={references} quarantaine /> };
  return offertes.voitContrats ? [listes, contrats, quarantaine] : [listes, quarantaine];
}

/**
 * Prix fournisseurs et contrats d'approvisionnement (VF-03, EF-09, EF-43 ; maquette 05) : un prix s'ajoute pour une période, il ne
 * s'écrase jamais ; un prix suspect reste en quarantaine jusqu'à son examen. Ce qui est proposé suit le périmètre rendu par le
 * serveur (VF-03b) : tout le tenant, le fournisseur rattaché ou les sites de l'utilisateur.
 */
export function PagePrixContrats({ peutCharger, peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const [actif, setActif] = useState(0);
  const lecture = useReferences();
  const references = lecture.data ?? AUCUNE_REFERENCE;
  const resume = useResumeQuarantaine();
  const nombre = resume.isSuccess ? aExaminer(resume.data) : 0;
  const onglets = useOnglets(references, capacites(references.perimetre, { peutCharger, peutEcrire }), nombre);
  return (
    <main>
      <h1>{t("tarification.titre")}</h1>
      <p>{t("tarification.explication")}</p>
      {lecture.isSuccess && <p>{t(`tarification.perimetre.${references.perimetre}`)}</p>}
      {resume.isSuccess && <BandeauQuarantaine resume={resume.data} onExaminer={() => setActif(onglets.length - 1)} />}
      {lecture.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.isSuccess && <Onglets libelle={t("tarification.onglets")} actif={actif} onChanger={setActif} onglets={onglets} />}
    </main>
  );
}
