package org.airtribe.library.model;

public record Branch(String id, String name) {
    public Branch {
        id = Text.require(id, "Branch id");
        name = Text.require(name, "Branch name");
    }
}
