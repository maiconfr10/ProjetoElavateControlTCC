package com.elevatecontrol.backend.support;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;

/** Ordem explicita de execucao entre a criacao do admin e o seed opcional. */
public final class StartupRunner implements ApplicationRunner, Ordered {
    private final int order;
    private final ApplicationRunner delegate;

    public StartupRunner(int order, ApplicationRunner delegate) {
        this.order = order;
        this.delegate = delegate;
    }

    @Override
    public int getOrder() { return order; }

    @Override
    public void run(ApplicationArguments arguments) throws Exception {
        delegate.run(arguments);
    }
}
