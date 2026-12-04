import { useEffect, useRef, useState, type RefObject } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useInstallations } from "../../application/cas-utilisation/useInstallations";
import { usePartenaires } from "../../application/cas-utilisation/usePartenaires";
import type { Installation } from "../../domaine/modele/Installation";
import { deNature, NATURES_PARTENAIRE, type Affectation, type NaturePartenaire, type Partenaire } from "../../domaine/modele/Partenaire";
import { PanneauAffectations } from "../composant/PanneauAffectations";
import { TableauPartenaires } from "../composant/TableauPartenaires";
import { ModaleAffectation } from "../modale/ModaleAffectation";
import { ModaleFinAffectation } from "../modale/ModaleFinAffectation";
import { ModaleNouveauPartenaire } from "../modale/ModaleNouveauPartenaire";

type Modale =
  | { readonly nature: "inscription"; readonly naturePartenaire: NaturePartenaire }
  | { readonly nature: "affectation"; readonly partenaire: Partenaire }
  | { readonly nature: "fin"; readonly partenaire: Partenaire; readonly affectation: Affectation; readonly site: string };

/** Une seule modale montée à la fois ; la démonter la ferme. */
interface ProprietesModale {
  readonly modale: Modale;
  readonly installations: readonly Installation[];
  readonly onFermer: () => void;
  readonly onTerminee: () => void;
}

function ModaleCourante({ modale, installations, onFermer, onTerminee }: ProprietesModale) {
  switch (modale.nature) {
    case "inscription":
      return <ModaleNouveauPartenaire nature={modale.naturePartenaire} onFermer={onFermer} />;
    case "affectation":
      return <ModaleAffectation partenaire={modale.partenaire} installations={installations} onFermer={onFermer} />;
    case "fin":
      return (
        <ModaleFinAffectation partenaire={modale.partenaire} affectation={modale.affectation} site={modale.site} onFermer={onFermer}
          onTerminee={onTerminee} />
      );
  }
}

interface ProprietesChoix {
  readonly partenaires: readonly Partenaire[];
  readonly nature: NaturePartenaire;
  readonly onChoisir: (nature: NaturePartenaire) => void;
}

/** Bascule entre prestataires et fournisseurs, avec le nombre de chacun (maquette 03-organisations). */
function ChoixNature({ partenaires, nature, onChoisir }: ProprietesChoix) {
  const { t } = useTranslation();
  return (
    <ul className="choix-listes" aria-label={t("organisation.partenaires.natures")}>
      {NATURES_PARTENAIRE.map((candidate) => (
        <li key={candidate}>
          <button type="button" aria-pressed={candidate === nature} onClick={() => onChoisir(candidate)}>
            {t(`organisation.partenaires.onglet.${candidate}`, { count: deNature(partenaires, candidate).length })}
          </button>
        </li>
      ))}
    </ul>
  );
}

interface ProprietesContenu {
  readonly nature: NaturePartenaire;
  readonly onNature: (nature: NaturePartenaire) => void;
  readonly onOuvrir: (modale: Modale) => void;
  readonly titreRef: RefObject<HTMLHeadingElement | null>;
}

/** États de la liste : chargement, erreur annoncée, liste vide, partenaires ; puis les affectations du prestataire choisi. */
function ContenuPartenaires({ nature, onNature, onOuvrir, titreRef }: ProprietesContenu) {
  const { t } = useTranslation();
  const partenaires = usePartenaires();
  const installations = useInstallations();
  const [choisi, setChoisi] = useState<Partenaire | null>(null);
  if (partenaires.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (partenaires.isError) return <AlerteErreur erreur={partenaires.error} />;
  const visibles = deNature(partenaires.data, nature);
  const sites = installations.data ?? [];
  return (
    <>
      <ChoixNature partenaires={partenaires.data} nature={nature} onChoisir={(nouvelle) => { onNature(nouvelle); setChoisi(null); }} />
      {visibles.length === 0
        ? <p>{t(`organisation.partenaires.aucun.${nature}`)}</p>
        : <TableauPartenaires partenaires={visibles} choisi={choisi?.id ?? null} onAffectations={setChoisi} />}
      {choisi !== null && (
        <PanneauAffectations partenaire={choisi} installations={sites} onAffecter={() => onOuvrir({ nature: "affectation", partenaire: choisi })}
          onTerminer={(affectation, site) => onOuvrir({ nature: "fin", partenaire: choisi, affectation, site })} titreRef={titreRef} />
      )}
    </>
  );
}

/** Organisations partenaires du donneur d'ordre : prestataires affectés aux sites, fournisseurs (VF-01b). */
export function PagePartenaires() {
  const { t } = useTranslation();
  const [nature, setNature] = useState<NaturePartenaire>("PRESTATAIRE");
  const [modale, setModale] = useState<Modale | null>(null);
  const installations = useInstallations();
  const titreAffectations = useRef<HTMLHeadingElement>(null);
  const rendreFocus = useRef(false);
  useEffect(() => {
    // Après la fin d'une affectation, son bouton « Terminer » disparaît : le focus revient au titre, une fois la modale démontée.
    if (!rendreFocus.current || modale !== null) return;
    rendreFocus.current = false;
    titreAffectations.current?.focus();
  }, [modale]);
  return (
    <main>
      <h1>{t("organisation.partenaires.titre")}</h1>
      <p>{t("organisation.partenaires.sousTitre")}</p>
      <div className="actions">
        <button type="button" onClick={() => setModale({ nature: "inscription", naturePartenaire: nature })}>
          {t("organisation.partenaires.nouvelle")}
        </button>
      </div>
      <ContenuPartenaires nature={nature} onNature={setNature} onOuvrir={setModale} titreRef={titreAffectations} />
      {modale !== null && (
        <ModaleCourante modale={modale} installations={installations.data ?? []} onFermer={() => setModale(null)}
          onTerminee={() => { rendreFocus.current = true; setModale(null); }} />
      )}
    </main>
  );
}
