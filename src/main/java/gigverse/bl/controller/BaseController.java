package gigverse.bl.controller;

import gigverse.bl.security.SessionContext;

import java.util.UUID;

public abstract class BaseController {

    protected final SessionContext session;

    protected BaseController(SessionContext session) {
        this.session = session;
    }

    protected UUID requireCurrentUser() {
        return session.currentUserId();
    }
}
