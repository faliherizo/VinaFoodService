import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "react-router";
import type { DemandeRecommandations, Proposition, Recommandations } from "../../domaine/modele/Recommandation";
import { demandeDepuis, parametresDe } from "../../domaine/regle/recommandation";
import { CartePropositions } from "../composant/CartePropositions";
import { ModaleRefusProposition } from "../modale/ModaleRefusProposition";

interface Proprietes {
  /** `menu.ecrire` : accepter et refuser les propositions. */
  readonly peutDecider: boolean;
}

interface Refus {
  readonly proposition: Proposition;
  readonly titre: string;
  readonly recommandations: Recommandations;
}

/**
 * Ramène le focus sur la commande qui a ouvert la modale, une fois celle-ci fermée (WCAG 2.4.3) ; sans commande (refus enregistré,
 * la carte disparaît), le focus va au titre des propositions qui annonce la décision.
 */
function useRetourFocus(ouverte: boolean): (commande: HTMLElement | null) => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (!ouverte) origine.current?.focus();
  }, [ouverte]);
  return (commande) => {
    origine.current = commande;
  };
}

/**
 * Volet « Propositions » de l'écran des recommandations (VF-19), composé dans la page par l'application : la demande (cycle,
 * stratégie, jour, horizon) vit dans l'adresse ; le refus s'écrit dans une modale `<dialog>`.
 */
export function PagePropositions({ peutDecider }: Proprietes) {
  const [parametres, setParametres] = useSearchParams();
  const [refus, setRefus] = useState<Refus | null>(null);
  const [annonce, setAnnonce] = useState("");
  const retenirOrigine = useRetourFocus(refus !== null);
  const demande = demandeDepuis(parametres);
  const demander = (suivante: DemandeRecommandations) => {
    setAnnonce("");
    setParametres(new URLSearchParams(parametresDe(suivante)));
  };
  return (
    <>
      <CartePropositions demande={demande} peutDecider={peutDecider} annonce={annonce} onDemande={demander} onDecidee={setAnnonce}
        onRefuser={(proposition, titre, commande, recommandations) => {
          retenirOrigine(commande);
          setRefus({ proposition, titre, recommandations });
        }} />
      {refus !== null && (
        <ModaleRefusProposition proposition={refus.proposition} titre={refus.titre} demande={demande} version={refus.recommandations.version}
          onFermer={() => setRefus(null)} onRefusee={(texte) => { retenirOrigine(null); setAnnonce(texte); }} />
      )}
    </>
  );
}
