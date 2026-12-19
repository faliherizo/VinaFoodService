import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterControle, useReferencesControle } from "../../application/cas-utilisation/useControlePrix";
import type { Transition } from "../../application/cas-utilisation/useControlePrix";
import type { DemandeCreee, FiltresControle, LigneControlee, NatureDemande, ReferencesControle } from "../../domaine/modele/ControlePrix";
import { FiltresControlePrix } from "../composant/FiltresControlePrix";
import { Onglets } from "../composant/Onglets";
import { PanneauDemandes } from "../composant/PanneauDemandes";
import { PanneauLignesControlees } from "../composant/PanneauLignesControlees";
import { ModaleDemande } from "../modale/ModaleDemande";
import { ModaleParametresControle } from "../modale/ModaleParametresControle";
import { ModalePreparerDemande } from "../modale/ModalePreparerDemande";
import { ModaleSaisieFacture } from "../modale/ModaleSaisieFacture";

interface Proprietes {
  /** `finance.controle.saisir` : saisir une facture, préparer une demande, consigner la réponse, constater le règlement. */
  readonly peutSaisir: boolean;
  /** `finance.controle.emettre` : émettre une demande préparée. */
  readonly peutEmettre: boolean;
  /** `finance.parametrer` : tolérances et seuil de double contrôle. */
  readonly peutParametrer: boolean;
}

type Modale = { readonly nature: "facture" } | { readonly nature: "parametres" } | { readonly nature: "demande"; readonly id: string }
  | { readonly nature: "preparer"; readonly ligne: LigneControlee; readonly suite: NatureDemande };

interface ProprietesModale {
  readonly modale: Modale | null;
  readonly references: ReferencesControle;
  readonly droits: { readonly peutSaisir: boolean; readonly peutEmettre: boolean };
  readonly annoncer: (message: string) => void;
  readonly onFermer: () => void;
}

function ModaleOuverte({ modale, references, droits, annoncer, onFermer }: ProprietesModale) {
  const { t } = useTranslation();
  if (modale === null) return null;
  if (modale.nature === "facture") {
    return <ModaleSaisieFacture devise={references.parametres.devise} onFermer={onFermer}
      onSaisie={(numero) => annoncer(t("controlePrix.annonce.facture", { numero }))} />;
  }
  if (modale.nature === "parametres") return <ModaleParametresControle onFermer={onFermer} />;
  if (modale.nature === "preparer") {
    return <ModalePreparerDemande ligne={modale.ligne} nature={modale.suite} onFermer={onFermer}
      onPreparee={(cree: DemandeCreee) => annoncer(t("controlePrix.annonce.preparee", { numero: cree.numero }))} />;
  }
  return <ModaleDemande demandeId={modale.id} peutSaisir={droits.peutSaisir} peutEmettre={droits.peutEmettre} onFermer={onFermer}
    onTerminee={(numero: string, acte: Transition["acte"]) => annoncer(t(`controlePrix.annonce.${acte}`, { numero }))} />;
}

/** Filtres gardés dans l'adresse ; sans semaine, celle du jour. */
function useFiltres(semaineCourante: string): [FiltresControle, (filtres: FiltresControle) => void] {
  const [parametres, setParametres] = useSearchParams();
  const filtres = { semaine: parametres.get("semaine") ?? semaineCourante, fournisseurId: parametres.get("fournisseur") ?? "",
    ecartsSeulement: parametres.get("ecarts") === "1" };
  const changer = (suivants: FiltresControle) => setParametres({ semaine: suivants.semaine,
    ...(suivants.fournisseurId === "" ? {} : { fournisseur: suivants.fournisseurId }), ...(suivants.ecartsSeulement ? { ecarts: "1" } : {}) });
  return [filtres, changer];
}

/** Contenu de la page une fois la portée et les tolérances lues. */
function Controle({ references, droits }: { readonly references: ReferencesControle; readonly droits: Proprietes }) {
  const { t } = useTranslation();
  const [filtres, changer] = useFiltres(references.semaineCourante);
  const [modale, setModale] = useState<Modale | null>(null);
  const [annonce, setAnnonce] = useState("");
  const exportation = useExporterControle();
  const enregistrer = useEnregistrerFichier();
  const saisie = droits.peutSaisir && references.perimetre !== "FOURNISSEUR";
  const annoncer = (message: string) => {
    setAnnonce(message);
    setModale(null);
  };
  const demander = saisie ? { onDemander: (ligne: LigneControlee) => setModale({ nature: "preparer", ligne, suite: ligne.suite ?? "CREDIT" }) } : {};
  const onglets = [
    { cle: "lignes", libelle: t("controlePrix.onglet.lignes"),
      contenu: <PanneauLignesControlees key={JSON.stringify(filtres)} filtres={filtres} references={references} {...demander} /> },
    { cle: "demandes", libelle: t("controlePrix.onglet.demandes"), contenu: <PanneauDemandes onOuvrir={(demande) => setModale({ nature: "demande", id: demande.id })} /> },
  ];
  return (
    <>
      <div className="barre-controle">
        <FiltresControlePrix t={t} fournisseurs={references.fournisseurs} filtres={filtres} onChanger={changer} />
        <div className="actions">
          <button type="button" disabled={exportation.isPending}
            onClick={() => exportation.mutate(filtres, { onSuccess: enregistrer })}>{t("controlePrix.exporter")}</button>
          {saisie && <button type="button" onClick={() => setModale({ nature: "facture" })}>{t("controlePrix.saisie.ouvrir")}</button>}
          {droits.peutParametrer && <button type="button" onClick={() => setModale({ nature: "parametres" })}>{t("controlePrix.parametres.ouvrir")}</button>}
        </div>
      </div>
      {exportation.isError && <AlerteErreur erreur={exportation.error} />}
      <p role="status" aria-live="polite" className="annonce">{annonce}</p>
      <Onglets libelle={t("controlePrix.onglets")} onglets={onglets} />
      <ModaleOuverte modale={modale} references={references} droits={{ peutSaisir: saisie, peutEmettre: droits.peutEmettre }} annoncer={annoncer}
        onFermer={() => setModale(null)} />
    </>
  );
}

/** Contrôle hebdomadaire des prix facturés, crédits et charges (VF-21, EF-43 ; maquette 17). */
export function PagePrixFactures(droits: Proprietes) {
  const { t } = useTranslation();
  const references = useReferencesControle();
  return (
    <main>
      <h1>{t("controlePrix.titre")}</h1>
      <p>{t("controlePrix.explication")}</p>
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.data !== undefined && <Controle references={references.data} droits={droits} />}
    </main>
  );
}
