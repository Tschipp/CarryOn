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

        Set<T> seen = null;
        while (entity != null) {
            T parent = parentOf.apply(entity);
            if (parent == entity) return entity;
            if (seen == null) seen = Collections.newSetFromMap(new IdentityHashMap<>());
            if (!seen.add(entity)) return null;
            entity = parent;
        }
        return null;
    }
}
