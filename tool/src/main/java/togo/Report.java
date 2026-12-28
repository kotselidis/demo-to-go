package togo;

import java.util.List;

/** Says in words what a demo needs. */
final class Report {

    private Report() {
    }

    static String of(String name, Build.Result r) {
        var out = new StringBuilder();
        long changes = r.problems().stream().filter(p -> p.kind() == Problem.Kind.CHANGE).count();
        out.append(name).append(changes == 0 ? ": runs in the browser" + (r.leftOut().isEmpty() ? "" : ", without some parts") : ": " + changes + (changes == 1 ? " thing stands" : " things stand") + " in the way").append('\n');
        long fine = r.kernels().stream().filter(k -> k.wgsl() != null && k.problems().stream().noneMatch(p -> p.kind() == Problem.Kind.CHANGE)).count();
        out.append("  Kernels: ").append(fine).append(" of ").append(r.kernels().size()).append(" work with WebGPU\n");
        if (!r.sockets().isEmpty() || !r.answers().isEmpty()) {
            out.append("  The page talks to Java through ").append(String.join(", ", java.util.stream.Stream.concat(r.sockets().stream(), r.answers().stream()).toList())).append('\n');
        }
        list(out, "  Has to change, or be left out:\n", r.problems().stream().filter(p -> p.kind() == Problem.Kind.CHANGE).toList());
        list(out, "  Good to know:\n", r.problems().stream().filter(p -> p.kind() == Problem.Kind.NOTE).toList());
        if (!r.leftOut().isEmpty()) {
            out.append("  Left out: ").append(String.join(", ", r.leftOut())).append('\n');
        }
        return out.toString();
    }

    private static void list(StringBuilder out, String title, List<Problem> all) {
        if (!all.isEmpty()) {
            out.append(title);
            for (var p : all) {
                out.append("    ").append(p.where()).append(p.place().isEmpty() || p.place().startsWith(p.where()) && p.where().contains(".html") ? "" : " (" + p.place() + ")").append(": ").append(p.text()).append('\n');
            }
        }
    }
}
