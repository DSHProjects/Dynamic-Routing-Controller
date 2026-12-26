import java.util.*;

public class ControllerTests {
    private static void expect(String label, Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        RoutingController controller = new RoutingController();

        List<String> nodes = List.of("R1", "R2", "R3", "R4", "R5");
        List<Link> links = List.of(
                new Link("R1", "R2", 10L),
                new Link("R2", "R3", 20L),
                new Link("R1", "R4", 5L),
                new Link("R4", "R5", 15L),
                new Link("R5", "R3", 5L));

        AuditRecord init = controller.handle(new InitialTopology("init", nodes, links));
        expect("initial generation", 1L, init.generation());
        expect("initial R1->R3", new RouteEntry("R4", 25L, true),
                controller.current().route("R1", "R3"));

        AuditRecord down = controller.handle(new LinkChange("down", "R4", "R5", false, 0L));
        expect("down generation", 2L, down.generation());
        expect("after failure R1->R3", new RouteEntry("R2", 30L, true),
                controller.current().route("R1", "R3"));

        AuditRecord up = controller.handle(new LinkChange("up", "R4", "R5", true, 15L));
        expect("up generation", 3L, up.generation());
        expect("after recovery R1->R3", new RouteEntry("R4", 25L, true),
                controller.current().route("R1", "R3"));

        boolean duplicateInitRejected = false;
        try {
            controller.handle(new InitialTopology("init-again", nodes, links));
        } catch (IllegalStateException expected) {
            duplicateInitRejected = true;
        }

        expect("duplicate INIT rejected", true, duplicateInitRejected);
        expect("rejected event did not advance generation", 3L,
                controller.current().generation());

        System.out.println("Controller integration checks passed");
    }
}