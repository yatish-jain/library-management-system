package org.airtribe.library.service;

import java.util.logging.Logger;
import org.airtribe.library.exception.*;
import org.airtribe.library.repository.Repository;

/** Shared lookup and rejection helpers, so every domain failure is logged exactly once. */
final class Rules {
    private Rules() { }

    static <T> T require(Repository<T> repository, String type, String id, Logger log) {
        return repository.findById(id).orElseThrow(() -> {
            EntityNotFoundException error = new EntityNotFoundException(type, id);
            log.warning(error.getMessage());
            return error;
        });
    }

    static BusinessRuleException reject(Logger log, String message) {
        log.warning(message);
        return new BusinessRuleException(message);
    }
}
