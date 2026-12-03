import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useRetirerCorrespondance, useRetirerPlage } from "../../application/cas-utilisation/useAnnuaire";
import type { CorrespondanceGroupe, ParametresAnnuaire, PlageReseau } from "../../domaine/modele/Annuaire";
import { SectionCorrespondancesGroupe } from "../composant/SectionCorrespondancesGroupe";
import { SectionParametresAnnuaire } from "../composant/SectionParametresAnnuaire";
import { SectionPlagesReseau } from "../composant/SectionPlagesReseau";
import { ModaleConfirmationRetrait } from "../modale/ModaleConfirmationRetrait";
import { ModaleNouvelleCorrespondance } from "../modale/ModaleNouvelleCorrespondance";
import { ModaleNouvellePlage } from "../modale/ModaleNouvellePlage";
import { ModaleParametresAnnuaire } from "../modale/ModaleParametresAnnuaire";

type Modale = { readonly nature: "parametres"; readonly parametres: ParametresAnnuaire } | { readonly nature: "correspondance" }
  | { readonly nature: "plage" } | { readonly nature: "retraitCorrespondance"; readonly correspondance: CorrespondanceGroupe }
  | { readonly nature: "retraitPlage"; readonly plage: PlageReseau };

interface ProprietesModale<T> {
  readonly cible: T;
  readonly onFermer: () => void;
}

function RetraitCorrespondance({ cible, onFermer }: ProprietesModale<CorrespondanceGroupe>) {
  const { t } = useTranslation();
  const retrait = useRetirerCorrespondance();
  return (
    <ModaleConfirmationRetrait titre={t("annuaire.groupes.retrait.titre")} message={t("annuaire.groupes.retrait.message", { groupe: cible.groupe })}
      action={t("annuaire.groupes.retrait.confirmer")} erreur={retrait.error} enCours={retrait.isPending}
      onConfirmer={() => { retrait.mutate(cible.id, { onSuccess: onFermer }); }} onFermer={onFermer} />
  );
}

function RetraitPlage({ cible, onFermer }: ProprietesModale<PlageReseau>) {
  const { t } = useTranslation();
  const retrait = useRetirerPlage();
  return (
    <ModaleConfirmationRetrait titre={t("annuaire.reseaux.retrait.titre")} message={t("annuaire.reseaux.retrait.message", { plage: cible.plage })}
      action={t("annuaire.reseaux.retrait.confirmer")} erreur={retrait.error} enCours={retrait.isPending}
      onConfirmer={() => { retrait.mutate(cible.id, { onSuccess: onFermer }); }} onFermer={onFermer} />
  );
}

function ModaleCourante({ modale, onFermer }: { readonly modale: Modale; readonly onFermer: () => void }) {
  switch (modale.nature) {
    case "parametres":
      return <ModaleParametresAnnuaire parametres={modale.parametres} onFermer={onFermer} />;
    case "correspondance":
      return <ModaleNouvelleCorrespondance onFermer={onFermer} />;
    case "plage":
      return <ModaleNouvellePlage onFermer={onFermer} />;
    case "retraitCorrespondance":
      return <RetraitCorrespondance cible={modale.correspondance} onFermer={onFermer} />;
    case "retraitPlage":
      return <RetraitPlage cible={modale.plage} onFermer={onFermer} />;
  }
}

interface Proprietes {
  /** `identite.administrer` : les écritures sont proposées (le serveur les refuse de toute façon sans elle). */
  readonly peutAdministrer: boolean;
}

/**
 * Annuaire et second facteur (VM-06, CA-16) : paramètres de l'annuaire LDAPS de l'organisme, correspondances groupe AD → rôle et
 * plages réseau internes, hors desquelles le second facteur est exigé. Lecture sous `identite.lire`.
 */
export function PageAnnuaire({ peutAdministrer }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  const si = <T,>(action: T): T | undefined => (peutAdministrer ? action : undefined);
  return (
    <main>
      <h1>{t("annuaire.titre")}</h1>
      <p>{t("annuaire.objet")}</p>
      <SectionParametresAnnuaire onModifier={si((parametres: ParametresAnnuaire) => { setModale({ nature: "parametres", parametres }); })} />
      <SectionCorrespondancesGroupe onAjouter={si(() => { setModale({ nature: "correspondance" }); })}
        onRetirer={si((correspondance: CorrespondanceGroupe) => { setModale({ nature: "retraitCorrespondance", correspondance }); })} />
      <SectionPlagesReseau onAjouter={si(() => { setModale({ nature: "plage" }); })}
        onRetirer={si((plage: PlageReseau) => { setModale({ nature: "retraitPlage", plage }); })} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => { setModale(null); }} />}
    </main>
  );
}
