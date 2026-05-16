import java.io.IOException;

// Functional interface representing a single deferred ESC/POS operation
@FunctionalInterface
public interface PrintCommand {
    void execute() throws IOException;
}
