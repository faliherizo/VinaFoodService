package ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Journal des commandes (MT-02 bis, règle 3 ; normes §3.4) : aucun gestionnaire ne journalise ; cet intercepteur écrit INFO
 * « traitée » (durée) ou « refusée » (code métier), sous l'opération du gestionnaire. Une exception imprévue n'est pas journalisée
 * ici : elle l'est une seule fois, avec sa pile, par {@code TraitementErreursController} ou la tâche qui l'attrape.
 */
@Aspect
@Component
public class JournalisationCommandesIntercepteur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(JournalisationCommandesIntercepteur.class);

    @Around("execution(public * ca.vinaitsolution.vinafoodservice..application.commande.gestionnaire.*Gestionnaire.traiter(..))")
    public Object journaliser(ProceedingJoinPoint commande) throws Throwable {
        try (ContexteJournal.Portee portee = ContexteJournal.passage(commande.getSignature().getDeclaringType().getSimpleName())) {
            return executer(commande);
        }
    }

    /** Dans la portée de l'opération : les ressources d'un try se ferment avant ses catch, l'opération manquerait au refus. */
    private static Object executer(ProceedingJoinPoint commande) throws Throwable {
        long debut = System.nanoTime();
        try {
            Object resultat = commande.proceed();
            JOURNAL.info("Commande traitée en {} ms", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - debut));
            return resultat;
        } catch (ExceptionMetier refus) {
            JOURNAL.info("Commande refusée : {}", refus.code());
            throw refus;
        }
    }
}
