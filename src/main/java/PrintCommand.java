import java.io.IOException;

@FunctionalInterface
public interface PrintCommand {
    void execute() throws IOException;
}
