package com.starwars.galaxy;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.extern.slf4j.Slf4j;

import java.util.Random;

@Slf4j
@ApplicationScoped
public class GalaxyLifecycle {

    private static final Random random = new Random();

    private static final String[] STARTUP_QUOTES = {
        "🚀 Hyperdrive initialized. The Modular Monolith awakens!",
        "✨ Welcome, young Padawan. Balance to the codebase, you will bring.",
        "🔮 Joda senses a great disturbance... in your unit tests.",
        "🛰️ Galaxy server online. Awaiting Jedi Council instructions...",
        "⚡ Virtual threads engaged. Thread starvation? Never heard of her.",
        "💾 Holocron loaded. Secrets of the ancients now accessible.",
        "🪐 Jedi Order operational. The dark side of blocking I/O shall not prevail.",
        "🤖 R2 says: *Beep boop! All systems nominal!*",
        "⚙️ Dependency injection? Only the Force provides.",
        "💫 Running on pure Java energy. The compiler approves.",
        "🔮 The Force flows through these modules. No container shall control them.",
    };

    void onStart(@Observes StartupEvent ev) {
        String quote = STARTUP_QUOTES[random.nextInt(STARTUP_QUOTES.length)];
        String banner = "\u001B[33m\n"
                + "*** JODA SAGA ORCHESTRATOR *** "
                + quote
                + "\u001B[32m";
        log.info(banner);
    }
}
