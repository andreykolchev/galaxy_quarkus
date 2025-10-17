package com.starwars.galaxy.joda;

import com.starwars.galaxy.force.Core;
import com.starwars.galaxy.force.EventChannel;
import com.starwars.galaxy.model.Messages.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Core.Singleton
public class JodaSagaOrchestrator {

    private final Map<String, SagaState> sagas = new ConcurrentHashMap<>();

    private final EventChannel<CheckJediRankCommand> jediCommands;
    private final EventChannel<CheckHolocronAccessLevelCommand> holocronCommands;
    private final EventChannel<ForceAccessDecisionEvent> jodaDecisions;

    public JodaSagaOrchestrator() {
        this.jediCommands = Core.getChannel("jedi.commands");
        this.holocronCommands = Core.getChannel("holocron.commands");
        this.jodaDecisions = Core.getChannel("joda.decisions");
        Core.<EventChannel<JediRankEvent>>getChannel("jedi.responses").addListener(this::onJediRank);
        Core.<EventChannel<HolocronAccessLevelEvent>>getChannel("holocron.responses").addListener(this::onHolocronAccess);
    }

    public void startSaga(String sagaId, String jediId, String holocronId) {
        sagas.put(sagaId, new SagaState(sagaId, jediId, holocronId, null, null));
        jediCommands.publish(new CheckJediRankCommand(sagaId, jediId));
//        log.info("Saga: {} started.", sagaId);
    }

    private void onJediRank(JediRankEvent evt) {
        SagaState saga = sagas.get(evt.sagaId());
        if (saga == null) return;
        saga.setRank(evt.rank());
        holocronCommands.publish(new CheckHolocronAccessLevelCommand(evt.sagaId(), saga.holocronId));
//        log.info("Saga: {} got Jedi rank: {}", evt.sagaId(), evt.rank());
    }

    private void onHolocronAccess(HolocronAccessLevelEvent evt) {
        SagaState saga = sagas.get(evt.sagaId());
        if (saga == null) return;
        //set access level
        saga.setAccessLevels(evt.accessLevels());
//        log.info("Saga: {} got Access levels: {}", evt.sagaId(), evt.accessLevels());
        //calculate access
        boolean allowed = saga.getAccessLevels().contains(saga.getRank());
        jodaDecisions.publish(new ForceAccessDecisionEvent(
                saga.sagaId,
                saga.jediId,
                saga.holocronId,
                saga.rank,
                saga.accessLevels,
                allowed));
        //remove from storage
        sagas.remove(evt.sagaId());
//        log.info("Saga: {} completed: Force access: {}", evt.sagaId(), allowed);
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