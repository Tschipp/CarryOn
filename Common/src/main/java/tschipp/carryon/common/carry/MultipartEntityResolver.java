package tschipp.carryon.common.carry;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Function;

final class MultipartEntityResolver {
    private MultipartEntityResolver() {
    }

    static <T> T resolve(T entity, boolean enabled, Function<T, T> parentOf) {
        if (!enabled) return entity;

        Set<T> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        while (entity != null && seen.add(entity)) {
            T parent = parentOf.apply(entity);
            if (parent == entity) return entity;
            entity = parent;
        }
        return null;
    }
}
