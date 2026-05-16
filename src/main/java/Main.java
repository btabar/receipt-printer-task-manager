import picocli.CommandLine;

import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        new CommandLine(new PrinterCli()).execute(args);
    }
}
