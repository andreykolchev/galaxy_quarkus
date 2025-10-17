package com.starwars.galaxy.holocron;

import com.starwars.galaxy.force.Core;
import com.starwars.galaxy.force.EventChannel;
import com.starwars.galaxy.model.Messages.CheckHolocronAccessLevelCommand;
import com.starwars.galaxy.model.Messages.HolocronAccessLevelEvent;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;

@Slf4j
@Core.Singleton
public class HolocronService {

    private static final Map<String, Set<String>> HOLOCRON_ACCESS = Map.of(
            "sith_artifacts", Set.of("MASTER"),
            "jedi_archives", Set.of("PADAWAN", "KNIGHT", "MASTER"),
            "youngling_lessons", Set.of("YOUNGLING", "PADAWAN")
    );

    private final EventChannel<HolocronAccessLevelEvent> holocronResponses;

    public HolocronService() {
        Core.<EventChannel<CheckHolocronAccessLevelCommand>>getChannel("holocron.commands").addListener(this::onCommand);
        this.holocronResponses = Core.getChannel("holocron.responses");
    }

    private void onCommand(CheckHolocronAccessLevelCommand evt) {
        Set<String> levels = HOLOCRON_ACCESS.getOrDefault(evt.holocronId(), Set.of());
        holocronResponses.publish(new HolocronAccessLevelEvent(evt.sagaId(), levels));
//        log.info("Holocron [{}] access levels -> {}", evt.holocronId(), levels);
    }
}