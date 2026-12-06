package com.fyp.security;

import com.fyp.model.ProjectRecord;
import com.fyp.model.Role;

public class AccessController {
    public boolean canCreateOrEdit(Role actorRole) {
        return actorRole == Role.STUDENT || actorRole == Role.COORDINATOR || actorRole == Role.SUPERVISOR;
    }

    public boolean canDelete(Role actorRole) {
        return actorRole == Role.COORDINATOR;
    }

    public boolean canAssignMarks(Role actorRole) {
        return actorRole == Role.SUPERVISOR || actorRole == Role.EVALUATOR || actorRole == Role.COORDINATOR;
    }

    public boolean canViewProject(Role actorRole, ProjectRecord record) {
        return record != null && actorRole != null;
    }
}
