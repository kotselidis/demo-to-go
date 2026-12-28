package io.quarkus.websockets.next;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import togo.web.Server;

public final class OpenConnections implements Iterable<WebSocketConnection> {

    public Collection<WebSocketConnection> listAll() {
        return List.copyOf(Server.connections());
    }

    public Stream<WebSocketConnection> stream() {
        return new ArrayList<>(Server.connections()).stream();
    }

    public Optional<WebSocketConnection> findByConnectionId(String id) {
        return stream().filter(c -> c.id().equals(id)).findFirst();
    }

    @Override
    public Iterator<WebSocketConnection> iterator() {
        return listAll().iterator();
    }
}
