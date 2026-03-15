package com.starwars.galaxy.joda;

import com.starwars.galaxy.force.Synchronizer;
import com.starwars.galaxy.model.Messages.ForceAccessDecisionEvent;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

@Slf4j
@Path("/joda/access")
@ApplicationScoped
public class JodaController {

    @Inject
    JodaSagaOrchestrator jodaSagaOrchestrator;

    private final Synchronizer<String, ForceAccessDecisionEvent> synchronizer = new Synchronizer<>();

    @Incoming("joda-decisions")
    public void onDecision(ForceAccessDecisionEvent message) {
        this.synchronizer.completeValue(message.sagaId(), message);
    }

    @POST
    @RunOnVirtualThread
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public ForceAccessDecisionEvent handle(AccessRequest body) {
        //start saga
        String sagaId = UUID.randomUUID().toString();
        jodaSagaOrchestrator.startSaga(sagaId, body.jediId, body.holocronId);
        //response
        return synchronizer.awaitValue(sagaId);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    static final class AccessRequest {
        private String jediId;
        private String holocronId;
    }
}