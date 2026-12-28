package io.quarkus.websockets.next;

import io.smallrye.mutiny.Uni;
import io.vertx.core.http.HttpServerRequest;

/** Who may connect. Nobody asks it here: only the page itself can reach its Java. */
public interface HttpUpgradeCheck {

    Uni<CheckResult> perform(HttpUpgradeContext call);

    interface HttpUpgradeContext {
        HttpServerRequest httpRequest();
    }

    final class CheckResult {

        public static Uni<CheckResult> permitUpgrade() {
            return Uni.item(new CheckResult());
        }

        public static Uni<CheckResult> rejectUpgrade(Integer status) {
            return Uni.item(new CheckResult());
        }
    }
}
