package com.starwars.galaxy;

import com.starwars.galaxy.force.Core;
import com.starwars.galaxy.force.EventChannel;
import lombok.extern.slf4j.Slf4j;

import java.util.Random;
import java.util.Set;

import static com.starwars.galaxy.model.Messages.*;

@Slf4j
public class GalaxyMain {

    private static final Random random = new Random();

    private static final String[] STARTUP_QUOTES = {
        "🌌 Galaxy Framework online. May the logs be ever in your favor.",
        "🚀 Hyperdrive initialized. The Modular Monolith awakens!",
        "✨ Welcome, young Padawan. Balance to the codebase, you will bring.",
        "🔮 Joda senses a great disturbance... in your unit tests.",
        "🛰️ Galaxy server online. Awaiting Jedi Council instructions...",
        "⚡ Virtual threads engaged. Thread starvation? Never heard of her.",
        "💾 Holocron loaded. Secrets of the ancients now accessible.",
        "🪐 Jedi Order operational. The dark side of blocking I/O shall not prevail.",
        "🤖 R2 says: *Beep boop! All systems nominal!*",
        "🌌 Galaxy Framework initialized. Wait... but it's not a framework?",
        "🚀 Booting the unbootable... no framework detected, pure Force engaged!",
        "⚙️ Dependency injection? Only the Force provides.",
        "✨ Welcome to the Galaxy Framework — handcrafted, not generated.",
        "💫 Running on pure Java energy. The compiler approves.",
        "🔮 The Force flows through these modules. No container shall control them.",
        "📦 Modular Monolith engaged. No YAML. No XML. No nonsense.",
        "👽 Warning: No frameworks detected. Proceeding with raw Force."
    };

    private static final String JODA_BANNER = "\u001B[33m\n"
            + "*** JODA SAGA ORCHESTRATOR *** "
            + STARTUP_QUOTES[random.nextInt(STARTUP_QUOTES.length)]
            + "\u001B[32m";

    public static void main(String[] args) {

        log.info(JODA_BANNER);

        Core.createServer(8080);

        // Galactic channels
        Core.registerChannelByName(new EventChannel<CheckJediRankCommand>("jedi.commands"));
        Core.registerChannelByName(new EventChannel<JediRankEvent>("jedi.responses"));
        Core.registerChannelByName(new EventChannel<CheckHolocronAccessLevelCommand>("holocron.commands"));
        Core.registerChannelByName(new EventChannel<HolocronAccessLevelEvent>("holocron.responses"));
        Core.registerChannelByName(new EventChannel<ForceAccessDecisionEvent>("joda.decisions"));

        // Register modules
        Core.registerAllComponentsFromPackages(Set.of(
                "com.starwars.galaxy.jedi",
                "com.starwars.galaxy.holocron",
                "com.starwars.galaxy.joda"
        ));

        // Register REST handlers
        Core.registerHandlersFromPackages(Set.of("com.starwars.galaxy.joda"));

        Core.startServer();

        // Add shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down galaxy framework...");
            Core.stopServer(1);
        }));
    }
}
