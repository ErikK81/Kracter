package me.erikk.kracter.individuality;

import java.util.Map;
import java.util.Set;

public final class IndividualityRules {

    private IndividualityRules() {
    }

    public static boolean withinLimit(int count, int minimum, int maximum) {
        return count >= minimum && count <= maximum;
    }

    public static String incompatibility(
            IndividualityDefinition candidate,
            Set<String> selected,
            Map<String, IndividualityDefinition> definitions
    ) {
        for (String selectedId : selected) {
            IndividualityDefinition selectedDefinition = definitions.get(selectedId);
            if (candidate.incompatibleWith().contains(selectedId)
                    || (selectedDefinition != null && selectedDefinition.incompatibleWith().contains(candidate.id()))) {
                return selectedDefinition == null ? selectedId : selectedDefinition.name();
            }
        }
        return null;
    }
}
