package me.erikk.kracter.individuality;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Explicit draft selection model, kept separate from GUI and effect application. */
public final class IndividualitySelection {

    private final Set<String> ids;

    public IndividualitySelection() {
        this(new LinkedHashSet<>());
    }

    public IndividualitySelection(Set<String> ids) {
        this.ids = ids;
    }

    public boolean contains(String id) {
        return ids.contains(id);
    }

    public void add(String id) {
        ids.add(id);
    }

    public void remove(String id) {
        ids.remove(id);
    }

    public void addAll(Collection<String> values) {
        ids.addAll(values);
    }

    public int size() {
        return ids.size();
    }

    public Set<String> mutableSet() {
        return ids;
    }

    public Set<String> copy() {
        return Set.copyOf(ids);
    }
}
