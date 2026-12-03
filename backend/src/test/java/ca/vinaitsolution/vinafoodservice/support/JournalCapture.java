package ca.vinaitsolution.vinafoodservice.support;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Capture les lignes d'un journal applicatif pendant un test (normes §3.4) : message, niveau, contexte (MDC), exception. */
public final class JournalCapture implements AutoCloseable {

    private final Logger journal;
    private final ListAppender<ILoggingEvent> lignes = new ListAppender<>();

    private JournalCapture(Class<?> source) {
        this.journal = (Logger) LoggerFactory.getLogger(source);
        lignes.start();
        journal.addAppender(lignes);
    }

    public static JournalCapture de(Class<?> source) {
        return new JournalCapture(source);
    }

    public List<ILoggingEvent> lignes() {
        return List.copyOf(lignes.list);
    }

    @Override
    public void close() {
        journal.detachAppender(lignes);
        lignes.stop();
    }
}
