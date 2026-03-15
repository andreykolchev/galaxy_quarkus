package com.starwars.galaxy.joda;

import com.starwars.galaxy.model.Messages.*;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@ApplicationScoped
public class JodaSagaOrchestrator {

    private final Map<String, SagaState> sagas = new ConcurrentHashMap<>();

    @Inject @Channel("jedi-commands")
    Emitter<CheckJediRankCommand> jediCommands;

    @Inject @Channel("holocron-commands")
    Emitter<CheckHolocronAccessLevelCommand> holocronCommands;

    @Inject @Channel("joda-decisions")
    Emitter<ForceAccessDecisionEvent> jodaDecisions;

    public void startSaga(String sagaId, String jediId, String holocronId) {
        sagas.put(sagaId, new SagaState(sagaId, jediId, holocronId, null, null));
        jediCommands.send(new CheckJediRankCommand(sagaId, jediId));
        log.info("Saga: {} started.", sagaId);
    }

    @Incoming("jedi-responses")
    @RunOnVirtualThread
    public void onJediRank(JediRankEvent evt) {
        SagaState saga = sagas.get(evt.sagaId());
        if (saga == null) return;
        saga.setRank(evt.rank());
        holocronCommands.send(new CheckHolocronAccessLevelCommand(evt.sagaId(), saga.holocronId));
        log.info("Saga: {} got Jedi rank: {}", evt.sagaId(), evt.rank());
    }

    @Incoming("holocron-responses")
    @RunOnVirtualThread
    public void onHolocronAccess(HolocronAccessLevelEvent evt) {
        SagaState saga = sagas.get(evt.sagaId());
        if (saga == null) return;
        //set access level
        saga.setAccessLevels(evt.accessLevels());
        log.info("Saga: {} got Access levels: {}", evt.sagaId(), evt.accessLevels());
        //calculate access
        boolean allowed = saga.getAccessLevels().contains(saga.getRank());
        jodaDecisions.send(new ForceAccessDecisionEvent(
                saga.sagaId,
                saga.jediId,
                saga.holocronId,
                saga.rank,
                saga.accessLevels,
                allowed));
        //remove from storage
        sagas.remove(evt.sagaId());
        log.info("Saga: {} completed: Force access: {}", evt.sagaId(), allowed);
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static final class SagaState {
        private String sagaId;
        private String jediId;
        private String holocronId;
        private String rank;
        private Set<String> accessLevels;
    }
}