package com.starwars.galaxy.jedi;

import com.starwars.galaxy.force.Core;
import com.starwars.galaxy.force.EventChannel;
import com.starwars.galaxy.model.Messages.CheckJediRankCommand;
import com.starwars.galaxy.model.Messages.JediRankEvent;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
@Core.Singleton
public class JediService {

    private static final Map<String, String> JEDI_RANKS = Map.of(
            "anakin", "KNIGHT",
            "obiwan", "MASTER",
            "ahsoka", "PADAWAN"
    );

    private final EventChannel<JediRankEvent> jediResponses;

    public JediService() {
        Core.<EventChannel<CheckJediRankCommand>>getChannel("jedi.commands").addListener(this::onCommand);
        this.jediResponses = Core.getChannel("jedi.responses");
    }

    private void onCommand(CheckJediRankCommand evt) {
        String rank = JEDI_RANKS.getOrDefault(evt.jediId(), "YOUNGLING");
        jediResponses.publish(new JediRankEvent(evt.sagaId(), rank));
//        log.info("Force rank of Jedi [{}] -> {}", evt.jediId(), rank);
    }
}
