package com.starwars.galaxy.jedi;

import com.starwars.galaxy.model.Messages.CheckJediRankCommand;
import com.starwars.galaxy.model.Messages.JediRankEvent;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.reactive.messaging.Outgoing;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
@ApplicationScoped
public class JediService {

    private static final Map<String, String> JEDI_RANKS = Map.of(
            "anakin", "KNIGHT",
            "obiwan", "MASTER",
            "ahsoka", "PADAWAN"
    );

    @Incoming("jedi-commands")
    @Outgoing("jedi-responses")
    @RunOnVirtualThread
    public JediRankEvent onCommand(CheckJediRankCommand evt) {
        String rank = JEDI_RANKS.getOrDefault(evt.jediId(), "YOUNGLING");
        log.info("Force rank of Jedi [{}] -> {}", evt.jediId(), rank);
        return new JediRankEvent(evt.sagaId(), rank);
    }
}
