package org.airtribe.library.service;

import java.util.Set;
import java.util.logging.Logger;
import org.airtribe.library.model.Patron;
import org.airtribe.library.repository.Repository;

public class PatronService {
    private static final Logger LOG = Logger.getLogger(PatronService.class.getName());
    private final Repository<Patron> patrons;

    public PatronService(Repository<Patron> patrons) { this.patrons = patrons; }

    public Patron add(String id, String name, String email, Set<String> genres) {
        Patron patron = new Patron(id, name, email, genres);
        if (patrons.findById(patron.id()).isPresent()) {
            throw Rules.reject(LOG, "Patron already exists: " + patron.id());
        }
        patrons.save(patron);
        LOG.info(() -> "Added patron " + patron.id());
        return patron;
    }

    public Patron update(String id, String name, String email, Set<String> genres) {
        get(id);
        Patron updated = new Patron(id, name, email, genres);
        patrons.save(updated);
        LOG.info(() -> "Updated patron " + id);
        return updated;
    }

    public Patron get(String id) { return Rules.require(patrons, "Patron", id, LOG); }
}
