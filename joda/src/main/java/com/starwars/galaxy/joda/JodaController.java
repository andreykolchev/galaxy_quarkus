package com.starwars.galaxy.joda;

import com.starwars.galaxy.force.Core;
import com.starwars.galaxy.force.EventChannel;
import com.starwars.galaxy.force.RestHandler;
import com.starwars.galaxy.force.Synchronizer;
import com.starwars.galaxy.model.Messages.ForceAccessDecisionEvent;
import com.starwars.galaxy.utils.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

import static com.starwars.galaxy.utils.WaitUtils.await;

@Slf4j
@Core.Resource("/joda/access")
public class JodaController extends RestHandler {

    private final JodaSagaOrchestrator jodaSagaOrchestrator;
    private final Synchronizer<String, ForceAccessDecisionEvent> synchronizer;

    public JodaController() {
        this.jodaSagaOrchestrator = Core.getInstanceByClass(JodaSagaOrchestrator.class);
        this.synchronizer = new Synchronizer<>();
        Core.<EventChannel<ForceAccessDecisionEvent>>getChannel("joda.decisions")
                .addListener(message -> this.synchronizer.completeValue(message.sagaId(), message));
    }

    @Override
    protected void handlePost(HttpExchange exchange) throws IOException {
        //prepare params
        AccessRequest body = JsonUtil.jsonToObject(readRequestBody(exchange), AccessRequest.class);
        //start saga
        String sagaId = UUID.randomUUID().toString();
        jodaSagaOrchestrator.startSaga(sagaId, body.jediId, body.holocronId);
        //response
        ForceAccessDecisionEvent access = synchronizer.awaitValue(sagaId);
        sendJsonResponse(exchange, 200, access);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    static final class AccessRequest {
        private String jediId;
        private String holocronId;
    }
}