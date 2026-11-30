package io.github.natanimn.telebof;

import io.github.natanimn.telebof.enums.Updates;
import io.github.natanimn.telebof.filters.FilterExecutor;
import io.github.natanimn.telebof.types.updates.TelegramUpdate;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

/**
 * A dispatcher class for updates
 * @author Natanim
 * @param <T>
 */
public class Dispatcher<T extends TelegramUpdate> {
    private final ConcurrentMap<Updates, CopyOnWriteArrayList<ConcurrentHashMap<FilterExecutor, UpdateHandler<T>>>> handlers;

    public Dispatcher(){
        handlers = new ConcurrentHashMap<>();
    }

    public boolean add(Updates obj, ConcurrentHashMap<FilterExecutor, UpdateHandler<T>> handler){
        return handlers.computeIfAbsent(obj, key -> new CopyOnWriteArrayList<>()).addIfAbsent(handler);
    }
    public List<ConcurrentHashMap<FilterExecutor, UpdateHandler<T>>> get(Updates updates){
        return handlers.get(updates);
    }

}
