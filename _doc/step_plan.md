This plan outlines the conversion of your custom "Galaxy" framework into a modern Quarkus-based modular monolith.

---

#### 1. Phase 1: Maven Infrastructure Update
*   **Root `pom.xml`**: Add the Quarkus BOM and Maven plugin.
    *   Add `<dependencyManagement>` with `io.quarkus:quarkus-bom`.
    *   Add the `quarkus-maven-plugin` to the `<build>` section.
*   **Module `pom.xml` Updates**:
    *   **Core**: Add `quarkus-arc` (for CDI) and `quarkus-messaging-smallrye` (for common message models).
    *   **Jedi/Holocron/Joda**: Add `quarkus-resteasy-reactive-jackson` (REST Support) and `quarkus-messaging-smallrye`.
    *   **App**: This becomes the deployment module. Add `quarkus-core`.

#### 2. Phase 2: CDI and Component Migration
*   **Remove Custom `Core` Framework**: Delete `com.starwars.galaxy.force.Core` and its registry logic.
*   **Annotate Components**:
    *   Replace `@Core.Singleton` with `@jakarta.enterprise.context.ApplicationScoped` in `JediService`, `HolocronService`, and `JodaSagaOrchestrator`.
*   **Refactor Injection**:
    *   Replace manual constructor lookups (`Core.getChannel(...)`, `Core.getInstanceByClass(...)`) with standard `@jakarta.inject.Inject` annotations.

#### 3. Phase 3: REST Resource Migration
*   **Refactor `JodaController`**:
    *   Remove `extends RestHandler`.
    *   Replace `@Core.Resource("/joda/access")` with `@jakarta.ws.rs.Path("/joda/access")`.
    *   Annotate the handle method with `@jakarta.ws.rs.POST`.
    *   Use `@io.quarkus.runtime.annotations.RunOnVirtualThread` to ensure the controller method executes on a virtual thread, allowing it to block while awaiting the saga result.

#### 4. Phase 4: Reactive Messaging Implementation
*   **Replace `EventChannel`**:
    *   Use SmallRye Reactive Messaging for inter-module communication.
*   **Jedi/Holocron Services**:
    *   Use `@Incoming("jedi-commands")` and `@Outgoing("jedi-responses")` on processing methods.
    *   Annotate with `@RunOnVirtualThread` if processing is blocking.
*   **Joda Orchestrator**:
    *   Inject `Emitter<CheckJediRankCommand>` to start the saga.
    *   Use `@Incoming` methods to receive responses from other modules and update the saga state.

#### 5. Phase 5: Virtual Threads Configuration
*   **Global Configuration**: In `app/src/main/resources/application.properties`, enable virtual threads by default:
    ```
*   **Method-level**: Explicitly use `@RunOnVirtualThread` on any JAX-RS or Messaging method that performs blocking operations (e.g., waiting for the `Synchronizer` or a `Future`).

#### 6. Phase 6: Channel Configuration
*   **`application.properties`**: Define the in-memory channels for inter-module communication:
    ```properties
    mp.messaging.incoming.jedi-commands.connector=smallrye-in-memory
    mp.messaging.outgoing.jedi-commands.connector=smallrye-in-memory
    # Repeat for jedi-responses, holocron-commands, holocron-responses, joda-decisions
    ```

#### 7. Phase 7: Application Lifecycle and Cleanup
*   **Remove `GalaxyMain.java`**: Quarkus manages the server lifecycle and startup.
*   **Startup logic**: Move any custom banners or initialization logic to a class using `@Observes StartupEvent`.
*   **Delete redundant utilities**: Remove `EventChannel.java`, `RestHandler.java`, and manual `JsonUtil.java` (Quarkus handles JSON via Jackson automatically).

---

### Key Technology Mapping
| Current Custom Logic | Quarkus Equivalent |
| :--- | :--- |
| `Core.Singleton` | `@ApplicationScoped` |
| `Core.Resource` | `@Path` / JAX-RS |
| `EventChannel` | `SmallRye Reactive Messaging` |
| `Core.getChannel` | `@Channel Emitter` / `@Incoming` |
| `Core.createServer` | `quarkus-resteasy-reactive` |
| `Virtual Threads` | `@RunOnVirtualThread` |
| `Synchronizer` | `CompletableFuture` or Reactive Patterns |