package togo.java.net.http;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import org.teavm.jso.JSObject;
import togo.web.Js;

public final class HttpHeaders {

    private final JSObject all;

    HttpHeaders(JSObject all) {
        this.all = all;
    }

    public Optional<String> firstValue(String name) {
        return Optional.ofNullable(Js.text(all, name.toLowerCase()));
    }

    public OptionalLong firstValueAsLong(String name) {
        var text = firstValue(name);
        return text.isPresent() ? OptionalLong.of(Long.parseLong(text.get())) : OptionalLong.empty();
    }

    public List<String> allValues(String name) {
        return firstValue(name).map(List::of).orElse(List.of());
    }
}
