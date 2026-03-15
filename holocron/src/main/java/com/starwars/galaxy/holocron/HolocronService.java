package com.starwars.galaxy.holocron;

import com.starwars.galaxy.model.Messages.CheckHolocronAccessLevelCommand;
import com.starwars.galaxy.model.Messages.HolocronAccessLevelEvent;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.reactive.messaging.Outgoing;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;

@Slf4j
@ApplicationScoped
public class HolocronService {

    private static final Map<String, Set<String>> HOLOCRON_ACCESS = Map.of(
            "sith_artifacts", Set.of("MASTER"),
            "jedi_archives", Set.of("PADAWAN", "KNIGHT", "MASTER"),
            "youngling_lessons", Set.of("YOUNGLING", "PADAWAN")
    );

    @Incoming("holocron-commands")
    @Outgoing("holocron-responses")
    @RunOnVirtualThread
    public HolocronAccessLevelEvent onCommand(CheckHolocronAccessLevelCommand evt) {
        Set<String> levels = HOLOCRON_ACCESS.getOrDefault(evt.holocronId(), Set.of());
        log.info("Holocron [{}] access levels -> {}", evt.holocronId(), levels);
        return new HolocronAccessLevelEvent(evt.sagaId(), levels);
    }
}