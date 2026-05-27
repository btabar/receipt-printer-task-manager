import picocli.CommandLine;

import java.io.IOException;

public class Main {
    // Entry point — hands args to Picocli, which parses flags and invokes PrinterCli.run()
    public static void main(String[] args) throws IOException {
        new CommandLine(new PrinterCli()).execute(args);
    }
}
